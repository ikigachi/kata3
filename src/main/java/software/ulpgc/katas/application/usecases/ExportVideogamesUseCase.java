package software.ulpgc.katas.application.usecases;

import software.ulpgc.katas.application.domain.model.Metadata;
import software.ulpgc.katas.application.domain.model.Videogame;
import software.ulpgc.katas.application.domain.model.VideogameExport;
import software.ulpgc.katas.application.ports.VideogameData;
import software.ulpgc.katas.application.ports.VideogameReader;
import software.ulpgc.katas.application.ports.VideogameWriter;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

public class ExportVideogamesUseCase {
    private final VideogameReader reader;
    private final VideogameWriter writer;

    public ExportVideogamesUseCase(VideogameReader reader, VideogameWriter writer) {
        this.reader = reader;
        this.writer = writer;
    }

    public VideogameExport execute(int count) throws IOException, InterruptedException {
        if (count < 1) throw new IllegalArgumentException("Count must be positive.");
        List<VideogameData> documents = reader.read(count);
        List<Videogame> videogames = documents.stream()
                .map(this::toVideogame)
                .flatMap(Optional::stream)
                .toList();
        VideogameExport result = new VideogameExport(videogames,
                new Metadata(documents.size(), videogames.size(), documents.size() - videogames.size()));
        writer.write(result);
        return result;
    }

    private Optional<Videogame> toVideogame(VideogameData data) {
        if (data.date() == null) return Optional.empty();
        try {
            int year = Instant.parse(data.date()).atOffset(ZoneOffset.UTC).getYear();
            return Optional.of(new Videogame(data.identifier(), data.title(), data.creator(), year));
        } catch (DateTimeException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
