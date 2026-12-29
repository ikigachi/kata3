package software.ulpgc.katas.application.usecases;

import software.ulpgc.katas.application.domain.model.Metadata;
import software.ulpgc.katas.application.domain.model.Book;
import software.ulpgc.katas.application.domain.model.BookExport;
import software.ulpgc.katas.application.ports.BookData;
import software.ulpgc.katas.application.ports.BookReader;
import software.ulpgc.katas.application.ports.BookWriter;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

public class ExportBooksUseCase {
    private final BookReader reader;
    private final BookWriter writer;

    public ExportBooksUseCase(BookReader reader, BookWriter writer) {
        this.reader = reader;
        this.writer = writer;
    }

    public BookExport execute(int count) throws IOException, InterruptedException {
        if (count < 1) throw new IllegalArgumentException("Count must be positive.");
        List<BookData> documents = reader.read(count);
        List<Book> books = documents.stream()
                .map(this::toBook)
                .flatMap(Optional::stream)
                .toList();
        BookExport result = new BookExport(books,
                new Metadata(documents.size(), books.size(), documents.size() - books.size()));
        writer.write(result);
        return result;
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
