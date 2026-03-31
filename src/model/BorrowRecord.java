package model;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class BorrowRecord {
    private final String recordId;
    private final String itemId;
    private final String userId;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;
    private LocalDate returnDate;
    private BorrowStatus status;

    public BorrowRecord(String recordId, String itemId, String userId, LocalDate borrowDate,
            LocalDate dueDate, LocalDate returnDate, BorrowStatus status) {
        this.recordId = recordId;
        this.itemId = itemId;
        this.userId = userId;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.status = status;
    }

    public String getRecordId() {
        return recordId;
    }

    public String getItemId() {
        return itemId;
    }

    public String getUserId() {
        return userId;
    }

    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public BorrowStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == BorrowStatus.ACTIVE || status == BorrowStatus.OVERDUE;
    }

    public boolean isOverdue(LocalDate referenceDate) {
        return isActive() && dueDate.isBefore(referenceDate);
    }

    public void close(LocalDate date) {
        this.returnDate = date;
        this.status = BorrowStatus.RETURNED;
    }

    public void refreshStatus(LocalDate referenceDate) {
        if (status == BorrowStatus.RETURNED) {
            return;
        }
        status = dueDate.isBefore(referenceDate) ? BorrowStatus.OVERDUE : BorrowStatus.ACTIVE;
    }

    public BorrowRecord copy() {
        return new BorrowRecord(recordId, itemId, userId, borrowDate, dueDate, returnDate, status);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("recordId", recordId);
        data.put("itemId", itemId);
        data.put("userId", userId);
        data.put("borrowDate", borrowDate.toString());
        data.put("dueDate", dueDate.toString());
        data.put("returnDate", returnDate == null ? null : returnDate.toString());
        data.put("status", status.name());
        return data;
    }

    public static BorrowRecord fromMap(Map<String, Object> data) {
        Object returnDate = data.get("returnDate");
        return new BorrowRecord(
                String.valueOf(data.get("recordId")),
                String.valueOf(data.get("itemId")),
                String.valueOf(data.get("userId")),
                LocalDate.parse(String.valueOf(data.get("borrowDate"))),
                LocalDate.parse(String.valueOf(data.get("dueDate"))),
                returnDate == null ? null : LocalDate.parse(String.valueOf(returnDate)),
                BorrowStatus.fromValue(String.valueOf(data.get("status")))
        );
    }
}
