package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import utils.IDGenerator;

public abstract class LibraryItem implements Borrowable {
    private final String id;
    private String title;
    private int year;
    private String category;
    private int totalCopies;
    private int availableCopies;
    private int borrowCount;
    private int accessCount;
    private final Queue<String> reservationQueue;

    protected LibraryItem(String id, String title, int year, String category, int totalCopies,
            int availableCopies, int borrowCount, int accessCount, Collection<String> reservationQueue) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.year = year;
        this.category = Objects.requireNonNull(category, "category");
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
        this.borrowCount = borrowCount;
        this.accessCount = accessCount;
        this.reservationQueue = new LinkedList<>();
        if (reservationQueue != null) {
            this.reservationQueue.addAll(reservationQueue);
        }
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getYear() {
        return year;
    }

    public String getCategory() {
        return category;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public int getBorrowCount() {
        return borrowCount;
    }

    public int getAccessCount() {
        return accessCount;
    }

    public List<String> getReservationQueueSnapshot() {
        return new ArrayList<>(reservationQueue);
    }

    public int getReservationCount() {
        return reservationQueue.size();
    }

    public void setBaseDetails(String title, int year, String category, int totalCopies) {
        int borrowedCopies = this.totalCopies - this.availableCopies;
        this.title = Objects.requireNonNull(title, "title");
        this.year = year;
        this.category = Objects.requireNonNull(category, "category");
        this.totalCopies = totalCopies;
        this.availableCopies = Math.max(0, totalCopies - borrowedCopies);
    }

    public void setAvailability(int availableCopies) {
        this.availableCopies = availableCopies;
    }

    public void setBorrowCount(int borrowCount) {
        this.borrowCount = borrowCount;
    }

    public void setAccessCount(int accessCount) {
        this.accessCount = accessCount;
    }

    public void replaceReservationQueue(Collection<String> queueEntries) {
        reservationQueue.clear();
        if (queueEntries != null) {
            reservationQueue.addAll(queueEntries);
        }
    }

    public void incrementAccessCount() {
        accessCount++;
    }

    public String pollNextReservation() {
        return reservationQueue.poll();
    }

    @Override
    public boolean isAvailable() {
        return availableCopies > 0;
    }

    @Override
    public BorrowRecord borrow(UserAccount user, LocalDate borrowDate, int loanDays) {
        if (!isAvailable()) {
            throw new IllegalStateException("Item is not currently available.");
        }
        availableCopies--;
        borrowCount++;
        incrementAccessCount();
        return new BorrowRecord(
                IDGenerator.next("REC"),
                id,
                user.getId(),
                borrowDate,
                borrowDate.plusDays(loanDays),
                null,
                BorrowStatus.ACTIVE
        );
    }

    @Override
    public boolean returnItem(UserAccount user, LocalDate returnDate) {
        if (availableCopies < totalCopies) {
            availableCopies++;
            incrementAccessCount();
            return true;
        }
        return false;
    }

    @Override
    public void reserve(String userId) {
        if (!reservationQueue.contains(userId)) {
            reservationQueue.offer(userId);
        }
    }

    public boolean matchesQuery(SearchField field, String query) {
        String normalizedQuery = normalize(query);
        return switch (field) {
            case TITLE -> normalize(title).contains(normalizedQuery);
            case AUTHOR -> normalize(getContributor()).contains(normalizedQuery);
            case TYPE -> normalize(getItemType().name()).contains(normalizedQuery);
        };
    }

    public int compareBy(SortField field, LibraryItem other) {
        return switch (field) {
            case TITLE -> normalize(title).compareTo(normalize(other.title));
            case AUTHOR -> normalize(getContributor()).compareTo(normalize(other.getContributor()));
            case YEAR -> Integer.compare(year, other.year);
        };
    }

    public Map<String, Object> toMap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("type", getItemType().name());
        data.put("id", id);
        data.put("title", title);
        data.put("year", year);
        data.put("category", category);
        data.put("totalCopies", totalCopies);
        data.put("availableCopies", availableCopies);
        data.put("borrowCount", borrowCount);
        data.put("accessCount", accessCount);
        data.put("reservationQueue", getReservationQueueSnapshot());
        data.putAll(toSpecificMap());
        return data;
    }

    public abstract ItemType getItemType();

    public abstract String getContributor();

    public abstract String getSubtitle();

    public abstract LibraryItem copy();

    protected abstract Map<String, Object> toSpecificMap();

    public static LibraryItem fromMap(Map<String, Object> data) {
        ItemType itemType = ItemType.fromValue(String.valueOf(data.get("type")));
        String id = String.valueOf(data.get("id"));
        String title = String.valueOf(data.get("title"));
        int year = ((Number) data.get("year")).intValue();
        String category = String.valueOf(data.get("category"));
        int totalCopies = ((Number) data.get("totalCopies")).intValue();
        int availableCopies = ((Number) data.get("availableCopies")).intValue();
        int borrowCount = ((Number) data.get("borrowCount")).intValue();
        int accessCount = ((Number) data.get("accessCount")).intValue();
        List<String> queueEntries = new ArrayList<>();
        Object queueObject = data.get("reservationQueue");
        if (queueObject instanceof List<?> queueList) {
            for (Object entry : queueList) {
                queueEntries.add(String.valueOf(entry));
            }
        }
        return switch (itemType) {
            case BOOK -> new Book(
                    id,
                    title,
                    year,
                    category,
                    totalCopies,
                    availableCopies,
                    borrowCount,
                    accessCount,
                    queueEntries,
                    String.valueOf(data.get("author")),
                    String.valueOf(data.get("isbn")),
                    String.valueOf(data.get("genre"))
            );
            case MAGAZINE -> new Magazine(
                    id,
                    title,
                    year,
                    category,
                    totalCopies,
                    availableCopies,
                    borrowCount,
                    accessCount,
                    queueEntries,
                    String.valueOf(data.get("publisher")),
                    String.valueOf(data.get("issueNumber")),
                    String.valueOf(data.get("month"))
            );
            case JOURNAL -> new Journal(
                    id,
                    title,
                    year,
                    category,
                    totalCopies,
                    availableCopies,
                    borrowCount,
                    accessCount,
                    queueEntries,
                    String.valueOf(data.get("author")),
                    String.valueOf(data.get("volume")),
                    String.valueOf(data.get("issueNumber")),
                    String.valueOf(data.get("doi"))
            );
        };
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    @Override
    public String toString() {
        return title + " (" + getItemType().name() + ")";
    }
}
