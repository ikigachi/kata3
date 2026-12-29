package software.ulpgc.katas;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.katas.application.domain.model.Metadata;
import software.ulpgc.katas.application.domain.model.Movie;
import software.ulpgc.katas.application.domain.model.MovieExport;
import software.ulpgc.katas.application.ports.MovieData;
import software.ulpgc.katas.application.usecases.ExportMoviesUseCase;
import software.ulpgc.katas.infrastructure.adapters.ArchiveJson;
import software.ulpgc.katas.infrastructure.adapters.JsonWriter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MoviePipelineTest {
    private MovieExport export(List<MovieData> documents) throws IOException, InterruptedException {
        var written = new ArrayList<MovieExport>();
        var useCase = new ExportMoviesUseCase(count -> documents, written::add);
        var result = useCase.execute(documents.size());
        assertEquals(List.of(result), written);
        return result;
    }

    @Test
    void convertsDatesToUtcAndPreservesOrder() throws Exception {
        var documents = List.of(
                new MovieData("id", "First", "Creator", "2000-01-01T00:00:00+01:00"),
                new MovieData("id2", "Second", "Creator", "2010-01-01T00:00:00Z"));
        assertEquals(List.of(new Movie("id", "First", "Creator", 1999),
                new Movie("id2", "Second", "Creator", 2010)), export(documents).movies());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "bad date", "2000-02-30T00:00:00Z", "0000-01-01T00:00:00Z"})
    void discardsInvalidDates(String date) throws Exception {
        var result = export(List.of(new MovieData("id", "Title", "Creator", date)));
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
        assertEquals(List.of(new Movie("id", "Test", "A, B", 2001),
                new Movie("ok", "Amélie", "Éva", 2001)), result.movies());
        assertEquals(new Metadata(7, 2, 5), result.metadata());
    }

    @Test
    void jsonCanBeReadAgainWithSpecialCharacters(@TempDir Path directory) throws IOException {
        Movie item = new Movie("id", "Example \"A\"\nEspaña\\B", "Creator", 2000);
        MovieExport expected = new MovieExport(List.of(item), new Metadata(1, 1, 0));
        Path output = directory.resolve("output.json");
        new JsonWriter(output).write(expected);
        assertEquals(expected, new Gson().fromJson(Files.readString(output), MovieExport.class));
    }

    @Test
    void domainRejectsInvalidObjectsWithoutDependingOnParser() {
        assertThrows(IllegalArgumentException.class, () -> new Movie("", "Example", "Creator", 2000));
        assertThrows(IllegalArgumentException.class, () -> new Movie("id", "Example", "Creator", 0));
    }

    @Test
    void exportProtectsItsCollection() {
        var items = new ArrayList<>(List.of(new Movie("id", "Example", "Creator", 2000)));
        var result = new MovieExport(items, new Metadata(1, 1, 0));
        items.clear();
        assertEquals(1, result.movies().size());
        assertThrows(UnsupportedOperationException.class, () -> result.movies().clear());
    }

    @Test
    void metadataRejectsInconsistentCounts() {
        assertThrows(IllegalArgumentException.class, () -> new Metadata(3, 2, 2));
        assertThrows(IllegalArgumentException.class, () -> new Metadata(-1, 0, -1));
    }

    @Test
    void rejectsMissingMetadata() {
        assertThrows(IllegalArgumentException.class, () -> new MovieExport(List.of(), null));
    }

    @Test
    void rejectsACountThatDoesNotMatchTheMovies() {
        var movie = new Movie("id", "Example", "Creator", 2000);
        assertThrows(IllegalArgumentException.class,
                () -> new MovieExport(List.of(movie), new Metadata(1, 0, 1)));
    }

    @Test
    void failedReadDoesNotInvokeWriter() {
        var failure = new IOException("Cannot read data");
        var useCase = new ExportMoviesUseCase(count -> { throw failure; }, export -> fail("Unexpected write"));
        assertSame(failure, assertThrows(IOException.class, () -> useCase.execute(10)));
    }

    @Test
    void failedWriteIsReportedToCaller() {
        var failure = new IOException("Cannot save export");
        var useCase = new ExportMoviesUseCase(count -> List.of(), export -> { throw failure; });
        assertSame(failure, assertThrows(IOException.class, () -> useCase.execute(10)));
    }
}
