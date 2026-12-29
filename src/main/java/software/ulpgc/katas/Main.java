package software.ulpgc.katas;

import software.ulpgc.katas.application.usecases.ExportVideogamesUseCase;
import software.ulpgc.katas.infrastructure.adapters.ArchiveJson;
import software.ulpgc.katas.infrastructure.adapters.ArchiveVideogameReader;
import software.ulpgc.katas.infrastructure.adapters.JsonWriter;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;

public class Main {
    private static final String DEFAULT_ENDPOINT = "https://archive.org/advancedsearch.php";

    public static void main(String[] args) {
        try {
            if (args.length > 2) throw new IllegalArgumentException("Usage: Main [endpoint] [count]");
            URI endpoint = URI.create(args.length > 0 ? args[0] : DEFAULT_ENDPOINT);
            int count = args.length > 1 ? Integer.parseInt(args[1]) : 10;
            Path output = Path.of("output.json");
            try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
                var reader = new ArchiveVideogameReader(client, new ArchiveJson(), endpoint, Duration.ofSeconds(15));
                var export = new ExportVideogamesUseCase(reader, new JsonWriter(output));
                var result = export.execute(count);
                System.out.println("JSON written to " + output);
                System.out.println(result.metadata());
            }
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid argument: " + e.getMessage());
            System.exit(2);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Request interrupted.");
            System.exit(1);
        } catch (IOException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }
}
