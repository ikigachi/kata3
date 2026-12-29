package software.ulpgc.katas.io;

import software.ulpgc.katas.model.BookData;

import java.io.IOException;
import java.util.List;

public interface BookReader {
    List<BookData> read(int count) throws IOException, InterruptedException;
}
