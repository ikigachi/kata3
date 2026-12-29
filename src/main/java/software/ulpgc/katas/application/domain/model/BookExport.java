package software.ulpgc.katas.application.domain.model;

import java.util.List;

public record BookExport(List<Book> books, Metadata metadata) {
    public BookExport {
        books = List.copyOf(books);
        if (metadata == null || metadata.validRecords() != books.size()) {
            throw new IllegalArgumentException("Metadata must match the number of exported books.");
        }
    }
}
