package software.ulpgc.katas.application.ports;

import java.io.IOException;
import java.util.List;

public interface VideogameReader {
    List<VideogameData> read(int count) throws IOException, InterruptedException;
}
