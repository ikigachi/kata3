package software.ulpgc.katas;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.katas.application.domain.model.Metadata;
import software.ulpgc.katas.application.usecases.ExportVideogamesUseCase;
import software.ulpgc.katas.infrastructure.adapters.ArchiveJson;
import software.ulpgc.katas.infrastructure.adapters.ArchiveVideogameReader;
import software.ulpgc.katas.infrastructure.adapters.JsonWriter;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ArchiveVideogameReaderTest {
    private final AtomicReference<String> request = new AtomicReference<>();
    private HttpServer server;
    private HttpClient client;
    private URI endpoint;
    private Path output;

    @BeforeEach
    void start(@TempDir Path temp) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/advancedsearch.php");
        server.start();
        client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        output = temp.resolve("output.json");
        Files.writeString(output, "previous export");
    }

    @AfterEach
    void stop() {
        if (server != null) server.stop(0);
        client.close();
    }

    private ArchiveVideogameReader reader() {
        return new ArchiveVideogameReader(client, new ArchiveJson(), endpoint, Duration.ofSeconds(3));
    }

    private ExportVideogamesUseCase export(ArchiveVideogameReader reader) {
        return new ExportVideogamesUseCase(reader, new JsonWriter(output));
    }

    private void respond(int status, String body) {
        server.createContext("/advancedsearch.php", exchange -> {
            try (exchange) {
                request.set(exchange.getRequestMethod() + " " + exchange.getRequestHeaders().getFirst("Accept")
                        + " " + URLDecoder.decode(exchange.getRequestURI().getRawQuery(), StandardCharsets.UTF_8));
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, status == 204 ? -1 : bytes.length);
                if (status != 204) exchange.getResponseBody().write(bytes);
            }
        });
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 10, 20})
    void sendsGetAndWritesExpectedJson(int count) throws Exception {
        respond(200, Files.readString(Path.of("src/main/resources/videogames-example.json")));
        var result = export(reader()).execute(count);
        assertEquals("GET application/json q=collection:softwarelibrary_msdos_games AND creator:* AND date:*"
                + "&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=date&rows=" + count + "&page=1&output=json", request.get());
        assertEquals(new Metadata(3, 2, 1), result.metadata());
        assertEquals(JsonParser.parseString(Files.readString(Path.of("src/test/resources/expected.json"))),
                JsonParser.parseString(Files.readString(output)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveCountBeforeCallingServer(int count) {
        respond(200, "{}");
        assertThrows(IllegalArgumentException.class, () -> export(reader()).execute(count));
        assertNull(request.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"file:///test", "relative", "https://example.org?q=x", "https://example.org#fragment"})
    void rejectsInvalidEndpoint(String value) {
        assertThrows(IllegalArgumentException.class,
                () -> new ArchiveVideogameReader(client, new ArchiveJson(), URI.create(value), Duration.ofSeconds(1)));
    }

    @ParameterizedTest
    @ValueSource(ints = {204, 404, 429, 500})
    void checksStatusBeforeReadingJson(int status) throws IOException {
        respond(status, "not JSON");
        assertFailure(reader(), "HTTP status: " + status);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "[]", "{}", "not JSON", "{'response':{'docs':[]}}",
            "{\"response\":null}", "{\"response\":{}}", "{\"response\":{\"docs\":null}}",
            "{\"response\":{\"docs\":{}}}", "{\"response\":{\"docs\":[]}} trailing"})
    void malformedOrMissingDataPreservesPreviousExport(String body) throws IOException {
        respond(200, body);
        assertFailure(reader(), "Invalid JSON response");
    }

    @Test
    void emptyCollectionIsAValidResponse() throws Exception {
        respond(200, "{\"response\":{\"docs\":[]}}");
        assertEquals(new Metadata(0, 0, 0), export(reader()).execute(1).metadata());
    }

    @Test
    void reportsConnectionFailure() throws IOException {
        server.stop(0);
        server = null;
        assertFailure(reader(), "Connection failed");
    }

    @Test
    void reportsRequestTimeout() throws IOException {
        var release = new CountDownLatch(1);
        server.createContext("/", exchange -> {
            try (exchange) {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        try {
            assertFailure(new ArchiveVideogameReader(client, new ArchiveJson(), endpoint, Duration.ofMillis(250)), "Request timed out");
        } finally {
            release.countDown();
        }
    }

    private void assertFailure(ArchiveVideogameReader reader, String message) throws IOException {
        var error = assertThrows(IOException.class, () -> export(reader).execute(10));
        assertTrue(error.getMessage().contains(message), error.getMessage());
        assertEquals("previous export", Files.readString(output));
    }
}
