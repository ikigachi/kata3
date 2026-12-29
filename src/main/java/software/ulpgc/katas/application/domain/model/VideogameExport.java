package software.ulpgc.katas.application.domain.model;

import java.util.List;

public record VideogameExport(List<Videogame> videogames, Metadata metadata) {
    public VideogameExport {
        videogames = List.copyOf(videogames);
        if (metadata == null || metadata.validRecords() != videogames.size()) {
            throw new IllegalArgumentException("Metadata must match the number of exported videogames.");
        }
    }
}
