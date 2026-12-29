package software.ulpgc.katas.application.ports;

import software.ulpgc.katas.application.domain.model.VideogameExport;

import java.io.IOException;

public interface VideogameWriter {
    void write(VideogameExport export) throws IOException;
}
