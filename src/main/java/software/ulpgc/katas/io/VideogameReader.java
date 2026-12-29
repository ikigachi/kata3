package software.ulpgc.katas.io;

import software.ulpgc.katas.model.VideogameData;

import java.io.IOException;
import java.util.List;

public interface VideogameReader {
    List<VideogameData> read(int count) throws IOException, InterruptedException;
}
