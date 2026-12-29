package software.ulpgc.katas;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.katas.application.domain.model.Metadata;
import software.ulpgc.katas.application.domain.model.Book;
import software.ulpgc.katas.application.domain.model.BookExport;
import software.ulpgc.katas.application.ports.BookData;
import software.ulpgc.katas.application.usecases.ExportBooksUseCase;
import software.ulpgc.katas.infrastructure.adapters.ArchiveJson;
import software.ulpgc.katas.infrastructure.adapters.JsonWriter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BookPipelineTest {
    private BookExport export(List<BookData> documents) throws IOException, InterruptedException {
        var written = new ArrayList<BookExport>();
        var useCase = new ExportBooksUseCase(count -> documents, written::add);
        var result = useCase.execute(documents.size());
        assertEquals(List.of(result), written);
        return result;
    }

    @Test
    void convertsDatesToUtcAndPreservesOrder() throws Exception {
        var documents = List.of(
                new BookData("id", "First", "Creator", "2000-01-01T00:00:00+01:00"),
                new BookData("id2", "Second", "Creator", "2010-01-01T00:00:00Z"));
        assertEquals(List.of(new Book("id", "First", "Creator", 1999),
                new Book("id2", "Second", "Creator", 2010)), export(documents).books());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "bad date", "2000-02-30T00:00:00Z", "0000-01-01T00:00:00Z"})
    void discardsInvalidDates(String date) throws Exception {
        var result = export(List.of(new BookData("id", "Title", "Creator", date)));
        assertEquals(new Metadata(1, 0, 1), result.metadata());
    }

    @Test
    void normalizesCreatorsAndDiscardsIncompleteRecords() throws Exception {
        String body = """
                {"response":{"numFound":500,"docs":[
                  {"identifier":" id ","title":"Test","creator":[" A ","B"],"date":"2001-01-01T00:00:00Z"},
                  null, {}, {"identifier":"incomplete"}, 42,
                  {"identifier":"bad","title":3,"creator":"A","date":"2001-01-01T00:00:00Z"},
                  {"identifier":"ok","title":"Amélie","creator":"Éva","date":"2001-01-01T00:00:00Z"}
                ]}}
                """;
        var result = export(new ArchiveJson().parse(body));
        assertEquals(List.of(new Book("id", "Test", "A, B", 2001),
                new Book("ok", "Amélie", "Éva", 2001)), result.books());
        assertEquals(new Metadata(7, 2, 5), result.metadata());
    }

    @Test
    void jsonCanBeReadAgainWithSpecialCharacters(@TempDir Path directory) throws IOException {
        Book item = new Book("id", "Example \"A\"\nEspaña\\B", "Creator", 2000);
        BookExport expected = new BookExport(List.of(item), new Metadata(1, 1, 0));
        Path output = directory.resolve("output.json");
        new JsonWriter(output).write(expected);
        assertEquals(expected, new Gson().fromJson(Files.readString(output), BookExport.class));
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

    @Test
    void rejectsMissingMetadata() {
        assertThrows(IllegalArgumentException.class, () -> new BookExport(List.of(), null));
    }

    @Test
    void rejectsACountThatDoesNotMatchTheBooks() {
        var book = new Book("id", "Example", "Creator", 2000);
        assertThrows(IllegalArgumentException.class,
                () -> new BookExport(List.of(book), new Metadata(1, 0, 1)));
    }

    @Test
    void failedReadDoesNotInvokeWriter() {
        var failure = new IOException("Cannot read data");
        var useCase = new ExportBooksUseCase(count -> { throw failure; }, export -> fail("Unexpected write"));
        assertSame(failure, assertThrows(IOException.class, () -> useCase.execute(10)));
    }

    @Test
    void failedWriteIsReportedToCaller() {
        var failure = new IOException("Cannot save export");
        var useCase = new ExportBooksUseCase(count -> List.of(), export -> { throw failure; });
        assertSame(failure, assertThrows(IOException.class, () -> useCase.execute(10)));
    }
}
