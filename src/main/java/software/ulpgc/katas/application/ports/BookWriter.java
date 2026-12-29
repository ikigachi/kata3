package software.ulpgc.katas.application.ports;

import software.ulpgc.katas.application.domain.model.BookExport;

import java.io.IOException;

public interface BookWriter {
    void write(BookExport export) throws IOException;
}
