package software.ulpgc.katas.infrastructure.adapters;

import software.ulpgc.katas.application.ports.VideogameData;
import software.ulpgc.katas.application.ports.VideogameReader;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

public class ArchiveVideogameReader implements VideogameReader {
    private final HttpClient client;
    private final ArchiveJson parser;
    private final URI endpoint;
    private final Duration timeout;

    public ArchiveVideogameReader(HttpClient client, ArchiveJson parser, URI endpoint, Duration timeout) {
        if (endpoint.getHost() == null || endpoint.getQuery() != null || endpoint.getFragment() != null
                || !("http".equalsIgnoreCase(endpoint.getScheme()) || "https".equalsIgnoreCase(endpoint.getScheme()))) {
            throw new IllegalArgumentException("Use an HTTP or HTTPS endpoint without a query or fragment.");
        }
        this.client = client;
        this.parser = parser;
        this.endpoint = endpoint;
        this.timeout = timeout;
    }

    @Override
    public List<VideogameData> read(int count) throws IOException, InterruptedException {
        HttpResponse<String> response = send(request(count));
        if (response.statusCode() != 200) {
            throw new IOException("Unexpected HTTP status: " + response.statusCode());
        }
        return parser.parse(response.body());
    }

    private HttpRequest request(int count) {
        String query = URLEncoder.encode("collection:softwarelibrary_msdos_games AND creator:* AND date:*", StandardCharsets.UTF_8);
        URI uri = URI.create(endpoint + "?q=" + query
                + "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator&fl%5B%5D=date"
                + "&rows=" + count + "&page=1&output=json");
        return HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("Accept", "application/json")
                .header("User-Agent", "kata3")
                .GET()
                .build();
    }

    private HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new IOException("Request timed out after waiting for " + endpoint.getHost(), e);
        } catch (IOException e) {
            throw new IOException("Connection failed for " + endpoint.getHost() + ": " + e.getClass().getSimpleName(), e);
        }
    }
}
