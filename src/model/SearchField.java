package model;

public enum SearchField {
    TITLE("Title"),
    AUTHOR("Author"),
    TYPE("Type");

    private final String label;

    SearchField(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
