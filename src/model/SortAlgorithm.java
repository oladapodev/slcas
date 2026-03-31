package model;

public enum SortAlgorithm {
    INSERTION_SORT("Insertion Sort"),
    MERGE_SORT("Merge Sort");

    private final String label;

    SortAlgorithm(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
