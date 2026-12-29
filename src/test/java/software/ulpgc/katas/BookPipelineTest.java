package software.ulpgc.katas;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.katas.io.ArchiveJson;
import software.ulpgc.katas.io.JsonWriter;
import software.ulpgc.katas.model.Metadata;
import software.ulpgc.katas.model.Book;
import software.ulpgc.katas.model.BookData;
import software.ulpgc.katas.model.BookExport;
import software.ulpgc.katas.service.BookTransformer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BookPipelineTest {
    private final BookTransformer transformer = new BookTransformer();

    @Test
    void convertsDatesToUtcAndPreservesOrder() {
        var documents = List.of(
                new BookData("id", "First", "Creator", "2000-01-01T00:00:00+01:00"),
                new BookData("id2", "Second", "Creator", "2010-01-01T00:00:00Z"));
        assertEquals(List.of(new Book("id", "First", "Creator", 1999),
                new Book("id2", "Second", "Creator", 2010)), transformer.transform(documents).books());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "bad date", "2000-02-30T00:00:00Z", "0000-01-01T00:00:00Z"})
    void discardsInvalidDates(String date) {
        var result = transformer.transform(List.of(new BookData("id", "Title", "Creator", date)));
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
        assertEquals(List.of(new Book("id", "Test", "A, B", 2001),
                new Book("ok", "Amélie", "Éva", 2001)), result.books());
        assertEquals(new Metadata(7, 2, 5), result.metadata());
    }

    @Test
    void jsonCanBeReadAgainWithSpecialCharacters() throws IOException {
        Book item = new Book("id", "Example \"A\"\nEspaña\\B", "Creator", 2000);
        BookExport expected = new BookExport(List.of(item), new Metadata(1, 1, 0));
        var output = new ByteArrayOutputStream();
        new JsonWriter().write(expected, output);
        assertEquals(expected, new Gson().fromJson(output.toString(StandardCharsets.UTF_8), BookExport.class));
    }

    @Test
    void domainRejectsInvalidObjectsWithoutDependingOnParser() {
        assertThrows(IllegalArgumentException.class, () -> new Book("", "Example", "Creator", 2000));
        assertThrows(IllegalArgumentException.class, () -> new Book("id", "Example", "Creator", 0));
    }

    @Test
    void exportProtectsItsCollection() {
        var items = new ArrayList<>(List.of(new Book("id", "Example", "Creator", 2000)));
        var result = new BookExport(items, new Metadata(1, 1, 0));
        items.clear();
        assertEquals(1, result.books().size());
        assertThrows(UnsupportedOperationException.class, () -> result.books().clear());
    }

    @Test
    void metadataRejectsInconsistentCounts() {
        assertThrows(IllegalArgumentException.class, () -> new Metadata(3, 2, 2));
        assertThrows(IllegalArgumentException.class, () -> new Metadata(-1, 0, -1));
    }
}
