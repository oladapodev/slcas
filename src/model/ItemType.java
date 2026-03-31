package model;

public enum ItemType {
    BOOK,
    MAGAZINE,
    JOURNAL;

    public static ItemType fromValue(String value) {
        return ItemType.valueOf(value.toUpperCase());
    }
}
