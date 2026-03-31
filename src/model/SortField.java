package model;

public enum SortField {
    TITLE("Title"),
    AUTHOR("Author"),
    YEAR("Year");

    private final String label;

    SortField(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
