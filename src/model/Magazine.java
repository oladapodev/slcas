package model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public class Magazine extends LibraryItem {
    private String publisher;
    private String issueNumber;
    private String month;

    public Magazine(String id, String title, int year, String category, int totalCopies, int availableCopies,
            int borrowCount, int accessCount, Collection<String> reservationQueue,
            String publisher, String issueNumber, String month) {
        super(id, title, year, category, totalCopies, availableCopies, borrowCount, accessCount, reservationQueue);
        this.publisher = publisher;
        this.issueNumber = issueNumber;
        this.month = month;
    }

    public void setSpecificDetails(String publisher, String issueNumber, String month) {
        this.publisher = publisher;
        this.issueNumber = issueNumber;
        this.month = month;
    }

    public String getPublisher() {
        return publisher;
    }

    public String getIssueNumber() {
        return issueNumber;
    }

    public String getMonth() {
        return month;
    }

    @Override
    public ItemType getItemType() {
        return ItemType.MAGAZINE;
    }

    @Override
    public String getContributor() {
        return publisher;
    }

    @Override
    public String getSubtitle() {
        return month + " | Issue: " + issueNumber;
    }

    @Override
    public LibraryItem copy() {
        return new Magazine(
                getId(),
                getTitle(),
                getYear(),
                getCategory(),
                getTotalCopies(),
                getAvailableCopies(),
                getBorrowCount(),
                getAccessCount(),
                getReservationQueueSnapshot(),
                publisher,
                issueNumber,
                month
        );
    }

    @Override
    protected Map<String, Object> toSpecificMap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("publisher", publisher);
        data.put("issueNumber", issueNumber);
        data.put("month", month);
        return data;
    }
}
