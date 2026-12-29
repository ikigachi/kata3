package software.ulpgc.katas.application.ports;

import java.io.IOException;
import java.util.List;

public interface MovieReader {
    List<MovieData> read(int count) throws IOException, InterruptedException;
}
