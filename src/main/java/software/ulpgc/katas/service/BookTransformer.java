package software.ulpgc.katas.service;

import software.ulpgc.katas.model.Metadata;
import software.ulpgc.katas.model.Book;
import software.ulpgc.katas.model.BookData;
import software.ulpgc.katas.model.BookExport;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

public class BookTransformer {
    public BookExport transform(List<BookData> documents) {
        List<Book> books = documents.stream()
                .map(this::toBook)
                .flatMap(Optional::stream)
                .toList();
        return new BookExport(books,
                new Metadata(documents.size(), books.size(), documents.size() - books.size()));
    }

    private Optional<Book> toBook(BookData data) {
        if (data.date() == null) return Optional.empty();
        try {
            int year = Instant.parse(data.date()).atOffset(ZoneOffset.UTC).getYear();
            return Optional.of(new Book(data.identifier(), data.title(), data.creator(), year));
        } catch (DateTimeException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
