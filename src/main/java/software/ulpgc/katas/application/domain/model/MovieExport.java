package software.ulpgc.katas.application.domain.model;

import java.util.List;

public record MovieExport(List<Movie> movies, Metadata metadata) {
    public MovieExport {
        movies = List.copyOf(movies);
        if (metadata == null || metadata.validRecords() != movies.size()) {
            throw new IllegalArgumentException("Metadata must match the number of exported movies.");
        }
    }
}
