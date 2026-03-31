package model;

public enum SearchMode {
    LINEAR("Linear Search"),
    BINARY("Binary Search"),
    RECURSIVE("Recursive Search");

    private final String label;

    SearchMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
