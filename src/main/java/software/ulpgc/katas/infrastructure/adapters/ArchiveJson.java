package software.ulpgc.katas.infrastructure.adapters;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import software.ulpgc.katas.application.ports.VideogameData;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class ArchiveJson {
    private final Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    public List<VideogameData> parse(String json) throws IOException {
        SearchResult result;
        try {
            result = gson.fromJson(json, SearchResult.class);
        } catch (JsonParseException e) {
            throw new IOException("Invalid JSON response: expected an Internet Archive search result.", e);
        }
        if (result == null || result.response() == null || result.response().docs() == null) {
            throw new IOException("Invalid JSON response: missing response.docs array.");
        }
        return result.response().docs().stream().map(this::document).toList();
    }

    private VideogameData document(JsonElement element) {
        if (!element.isJsonObject()) return new VideogameData("", "", "", "");
        JsonObject doc = element.getAsJsonObject();
        return new VideogameData(text(doc.get("identifier")), text(doc.get("title")),
                creators(doc.get("creator")), text(doc.get("date")));
    }

    private String creators(JsonElement value) {
        if (value == null || !value.isJsonArray()) return text(value);
        return value.getAsJsonArray().asList().stream()
                .map(this::text)
                .filter(name -> !name.isBlank())
                .collect(Collectors.joining(", "));
    }

    private String text(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) return "";
        return value.getAsString().strip();
    }

    private record SearchResult(Page response) {}
    private record Page(List<JsonElement> docs) {}
}
