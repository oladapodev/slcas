package model;

public enum BorrowStatus {
    ACTIVE,
    RETURNED,
    OVERDUE;

    public static BorrowStatus fromValue(String value) {
        return BorrowStatus.valueOf(value.toUpperCase());
    }
}
