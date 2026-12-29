package software.ulpgc.katas.service;

import software.ulpgc.katas.model.Metadata;
import software.ulpgc.katas.model.Videogame;
import software.ulpgc.katas.model.VideogameData;
import software.ulpgc.katas.model.VideogameExport;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

public class VideogameTransformer {
    public VideogameExport transform(List<VideogameData> documents) {
        List<Videogame> videogames = documents.stream()
                .map(this::toVideogame)
                .flatMap(Optional::stream)
                .toList();
        return new VideogameExport(videogames,
                new Metadata(documents.size(), videogames.size(), documents.size() - videogames.size()));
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
