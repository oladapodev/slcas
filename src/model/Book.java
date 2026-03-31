package model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public class Book extends LibraryItem {
    private String author;
    private String isbn;
    private String genre;

    public Book(String id, String title, int year, String category, int totalCopies, int availableCopies,
            int borrowCount, int accessCount, Collection<String> reservationQueue,
            String author, String isbn, String genre) {
        super(id, title, year, category, totalCopies, availableCopies, borrowCount, accessCount, reservationQueue);
        this.author = author;
        this.isbn = isbn;
        this.genre = genre;
    }

    public void setSpecificDetails(String author, String isbn, String genre) {
        this.author = author;
        this.isbn = isbn;
        this.genre = genre;
    }

    public String getAuthor() {
        return author;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getGenre() {
        return genre;
    }

    @Override
    public ItemType getItemType() {
        return ItemType.BOOK;
    }

    @Override
    public String getContributor() {
        return author;
    }

    @Override
    public String getSubtitle() {
        return genre + " | ISBN: " + isbn;
    }

    @Override
    public LibraryItem copy() {
        return new Book(
                getId(),
                getTitle(),
                getYear(),
                getCategory(),
                getTotalCopies(),
                getAvailableCopies(),
                getBorrowCount(),
                getAccessCount(),
                getReservationQueueSnapshot(),
                author,
                isbn,
                genre
        );
    }

    @Override
    protected Map<String, Object> toSpecificMap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("author", author);
        data.put("isbn", isbn);
        data.put("genre", genre);
        return data;
    }
}
