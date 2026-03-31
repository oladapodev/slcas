package model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public class Journal extends LibraryItem {
    private String author;
    private String volume;
    private String issueNumber;
    private String doi;

    public Journal(String id, String title, int year, String category, int totalCopies, int availableCopies,
            int borrowCount, int accessCount, Collection<String> reservationQueue,
            String author, String volume, String issueNumber, String doi) {
        super(id, title, year, category, totalCopies, availableCopies, borrowCount, accessCount, reservationQueue);
        this.author = author;
        this.volume = volume;
        this.issueNumber = issueNumber;
        this.doi = doi;
    }

    public void setSpecificDetails(String author, String volume, String issueNumber, String doi) {
        this.author = author;
        this.volume = volume;
        this.issueNumber = issueNumber;
        this.doi = doi;
    }

    public String getAuthor() {
        return author;
    }

    public String getVolume() {
        return volume;
    }

    public String getIssueNumber() {
        return issueNumber;
    }

    public String getDoi() {
        return doi;
    }

    @Override
    public ItemType getItemType() {
        return ItemType.JOURNAL;
    }

    @Override
    public String getContributor() {
        return author;
    }

    @Override
    public String getSubtitle() {
        return "Vol. " + volume + " | Issue: " + issueNumber;
    }

    @Override
    public LibraryItem copy() {
        return new Journal(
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
                volume,
                issueNumber,
                doi
        );
    }

    @Override
    protected Map<String, Object> toSpecificMap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("author", author);
        data.put("volume", volume);
        data.put("issueNumber", issueNumber);
        data.put("doi", doi);
        return data;
    }
}
