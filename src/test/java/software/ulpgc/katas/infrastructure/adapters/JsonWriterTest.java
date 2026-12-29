package software.ulpgc.katas.infrastructure.adapters;

import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.katas.application.domain.model.Metadata;
import software.ulpgc.katas.application.domain.model.BookExport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonWriterTest {
    @TempDir
    Path directory;
    private final BookExport export = new BookExport(List.of(), new Metadata(0, 0, 0));

    @Test
    void partialSerializationLeavesOriginalFileIntact() throws IOException {
        var failure = new IOException("Interrupted after writing the first field");
        var adapter = new TypeAdapter<BookExport>() {
            @Override
            public void write(com.google.gson.stream.JsonWriter writer, BookExport value) throws IOException {
                writer.beginObject().name("books").beginArray().endArray();
                writer.flush();
                throw failure;
            }

            @Override
            public BookExport read(JsonReader reader) {
                throw new UnsupportedOperationException();
            }
        };
        var gson = new GsonBuilder().registerTypeAdapter(BookExport.class, adapter).create();
        Path original = Files.writeString(directory.resolve("output.json"), "previous export");
        var writer = new JsonWriter(original, gson);

        IOException error = assertThrows(IOException.class, () -> writer.write(export));

        assertSame(failure, error);
        assertEquals("previous export", Files.readString(original));
        assertOnlyEntry(original);
    }

    @Test
    void failedReplacementCleansUpTemporaryFile() throws IOException {
        Path existing = Files.createDirectory(directory.resolve("output.json"));
        Path marker = Files.writeString(existing.resolve("marker"), "untouched");
        var writer = new JsonWriter(existing);
        assertThrows(IOException.class, () -> writer.write(export));
        assertEquals("untouched", Files.readString(marker));
        assertOnlyEntry(existing);
    }

    private void assertOnlyEntry(Path expected) throws IOException {
        try (var entries = Files.list(directory)) {
            assertEquals(List.of(expected), entries.toList());
        }
    }
}
