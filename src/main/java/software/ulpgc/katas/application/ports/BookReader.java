package software.ulpgc.katas.application.ports;

import java.io.IOException;
import java.util.List;

public interface BookReader {
    List<BookData> read(int count) throws IOException, InterruptedException;
}
