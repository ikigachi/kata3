package software.ulpgc.katas.application.ports;

import software.ulpgc.katas.application.domain.model.MovieExport;

import java.io.IOException;

public interface MovieWriter {
    void write(MovieExport export) throws IOException;
}
