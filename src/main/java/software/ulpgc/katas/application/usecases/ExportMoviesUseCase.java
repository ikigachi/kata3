package software.ulpgc.katas.application.usecases;

import software.ulpgc.katas.application.domain.model.Metadata;
import software.ulpgc.katas.application.domain.model.Movie;
import software.ulpgc.katas.application.domain.model.MovieExport;
import software.ulpgc.katas.application.ports.MovieData;
import software.ulpgc.katas.application.ports.MovieReader;
import software.ulpgc.katas.application.ports.MovieWriter;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

public class ExportMoviesUseCase {
    private final MovieReader reader;
    private final MovieWriter writer;

    public ExportMoviesUseCase(MovieReader reader, MovieWriter writer) {
        this.reader = reader;
        this.writer = writer;
    }

    public MovieExport execute(int count) throws IOException, InterruptedException {
        if (count < 1) throw new IllegalArgumentException("Count must be positive.");
        List<MovieData> documents = reader.read(count);
        List<Movie> movies = documents.stream()
                .map(this::toMovie)
                .flatMap(Optional::stream)
                .toList();
        MovieExport result = new MovieExport(movies,
                new Metadata(documents.size(), movies.size(), documents.size() - movies.size()));
        writer.write(result);
        return result;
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
