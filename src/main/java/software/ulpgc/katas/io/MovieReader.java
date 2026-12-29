package software.ulpgc.katas.io;

import software.ulpgc.katas.model.MovieData;

import java.io.IOException;
import java.util.List;

public interface MovieReader {
    List<MovieData> read(int count) throws IOException, InterruptedException;
}
