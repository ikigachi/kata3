package software.ulpgc.katas.infrastructure.adapters;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import software.ulpgc.katas.application.domain.model.VideogameExport;
import software.ulpgc.katas.application.ports.VideogameWriter;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

public class JsonWriter implements VideogameWriter {
    private final Path destination;
    private final Gson gson;

    public JsonWriter(Path destination) {
        this(destination, new GsonBuilder().setPrettyPrinting().create());
    }

    JsonWriter(Path destination, Gson gson) {
        this.destination = destination.toAbsolutePath();
        this.gson = gson;
    }

    @Override
    public void write(VideogameExport export) throws IOException {
        Path temporary = Files.createTempFile(destination.getParent(), ".videogames-", ".tmp");
        try {
            serialize(export, temporary);
            Files.move(temporary, destination, ATOMIC_MOVE, REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            throw new IOException("Atomic replacement is unavailable for " + destination, e);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private void serialize(VideogameExport export, Path temporary) throws IOException {
        try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            gson.toJson(export, writer);
        } catch (JsonIOException e) {
            if (e.getCause() instanceof IOException failure) throw failure;
            throw new IOException("Could not write the videogame export.", e);
        }
    }
}
