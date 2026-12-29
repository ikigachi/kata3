package software.ulpgc.katas.service;

import software.ulpgc.katas.model.Metadata;
import software.ulpgc.katas.model.Movie;
import software.ulpgc.katas.model.MovieData;
import software.ulpgc.katas.model.MovieExport;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

public class MovieTransformer {
    public MovieExport transform(List<MovieData> documents) {
        List<Movie> movies = documents.stream()
                .map(this::toMovie)
                .flatMap(Optional::stream)
                .toList();
        return new MovieExport(movies,
                new Metadata(documents.size(), movies.size(), documents.size() - movies.size()));
    }

    private Optional<Movie> toMovie(MovieData data) {
        if (data.date() == null) return Optional.empty();
        try {
            int year = Instant.parse(data.date()).atOffset(ZoneOffset.UTC).getYear();
            return Optional.of(new Movie(data.identifier(), data.title(), data.creator(), year));
        } catch (DateTimeException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
