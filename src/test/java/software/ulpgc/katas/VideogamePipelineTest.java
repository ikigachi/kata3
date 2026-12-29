package software.ulpgc.katas;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.katas.io.ArchiveJson;
import software.ulpgc.katas.io.JsonWriter;
import software.ulpgc.katas.model.Metadata;
import software.ulpgc.katas.model.Videogame;
import software.ulpgc.katas.model.VideogameData;
import software.ulpgc.katas.model.VideogameExport;
import software.ulpgc.katas.service.VideogameTransformer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VideogamePipelineTest {
    private final VideogameTransformer transformer = new VideogameTransformer();

    @Test
    void convertsDatesToUtcAndPreservesOrder() {
        var documents = List.of(
                new VideogameData("id", "First", "Creator", "2000-01-01T00:00:00+01:00"),
                new VideogameData("id2", "Second", "Creator", "2010-01-01T00:00:00Z"));
        assertEquals(List.of(new Videogame("id", "First", "Creator", 1999),
                new Videogame("id2", "Second", "Creator", 2010)), transformer.transform(documents).videogames());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "bad date", "2000-02-30T00:00:00Z", "0000-01-01T00:00:00Z"})
    void discardsInvalidDates(String date) {
        var result = transformer.transform(List.of(new VideogameData("id", "Title", "Creator", date)));
        assertEquals(new Metadata(1, 0, 1), result.metadata());
    }

    @Test
    void normalizesCreatorsAndDiscardsIncompleteRecords() throws IOException {
        String body = """
                {"response":{"numFound":500,"docs":[
                  {"identifier":" id ","title":"Test","creator":[" A ","B"],"date":"2001-01-01T00:00:00Z"},
                  null, {}, {"identifier":"incomplete"}, 42,
                  {"identifier":"bad","title":3,"creator":"A","date":"2001-01-01T00:00:00Z"},
                  {"identifier":"ok","title":"Amélie","creator":"Éva","date":"2001-01-01T00:00:00Z"}
                ]}}
                """;
        var result = transformer.transform(new ArchiveJson().parse(body));
        assertEquals(List.of(new Videogame("id", "Test", "A, B", 2001),
                new Videogame("ok", "Amélie", "Éva", 2001)), result.videogames());
        assertEquals(new Metadata(7, 2, 5), result.metadata());
    }

    @Test
    void jsonCanBeReadAgainWithSpecialCharacters() throws IOException {
        Videogame item = new Videogame("id", "Example \"A\"\nEspaña\\B", "Creator", 2000);
        VideogameExport expected = new VideogameExport(List.of(item), new Metadata(1, 1, 0));
        var output = new ByteArrayOutputStream();
        new JsonWriter().write(expected, output);
        assertEquals(expected, new Gson().fromJson(output.toString(StandardCharsets.UTF_8), VideogameExport.class));
    }

    @Test
    void domainRejectsInvalidObjectsWithoutDependingOnParser() {
        assertThrows(IllegalArgumentException.class, () -> new Videogame("", "Example", "Creator", 2000));
        assertThrows(IllegalArgumentException.class, () -> new Videogame("id", "Example", "Creator", 0));
    }

    @Test
    void exportProtectsItsCollection() {
        var items = new ArrayList<>(List.of(new Videogame("id", "Example", "Creator", 2000)));
        var result = new VideogameExport(items, new Metadata(1, 1, 0));
        items.clear();
        assertEquals(1, result.videogames().size());
        assertThrows(UnsupportedOperationException.class, () -> result.videogames().clear());
    }

    @Test
    void metadataRejectsInconsistentCounts() {
        assertThrows(IllegalArgumentException.class, () -> new Metadata(3, 2, 2));
        assertThrows(IllegalArgumentException.class, () -> new Metadata(-1, 0, -1));
    }
}
