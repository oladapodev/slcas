package controller;

import java.util.ArrayList;
import java.util.List;
import model.LibraryItem;
import model.SortAlgorithm;
import model.SortField;

public class SortEngine {
    public void sort(List<LibraryItem> items, SortField field, SortAlgorithm algorithm) {
        if (items == null || items.size() < 2) {
            return;
        }
        if (algorithm == SortAlgorithm.INSERTION_SORT) {
            insertionSort(items, field);
        } else {
            List<LibraryItem> sorted = mergeSort(new ArrayList<>(items), field);
            for (int index = 0; index < sorted.size(); index++) {
                items.set(index, sorted.get(index));
            }
        }
    }

    private void insertionSort(List<LibraryItem> items, SortField field) {
        for (int index = 1; index < items.size(); index++) {
            LibraryItem current = items.get(index);
            int previousIndex = index - 1;
            while (previousIndex >= 0 && items.get(previousIndex).compareBy(field, current) > 0) {
                items.set(previousIndex + 1, items.get(previousIndex));
                previousIndex--;
            }
            items.set(previousIndex + 1, current);
        }
    }

    private List<LibraryItem> mergeSort(List<LibraryItem> items, SortField field) {
        if (items.size() <= 1) {
            return items;
        }
        int midpoint = items.size() / 2;
        List<LibraryItem> left = mergeSort(new ArrayList<>(items.subList(0, midpoint)), field);
        List<LibraryItem> right = mergeSort(new ArrayList<>(items.subList(midpoint, items.size())), field);
        return merge(left, right, field);
    }

    private List<LibraryItem> merge(List<LibraryItem> left, List<LibraryItem> right, SortField field) {
        ArrayList<LibraryItem> merged = new ArrayList<>();
        int leftIndex = 0;
        int rightIndex = 0;
        while (leftIndex < left.size() && rightIndex < right.size()) {
            if (left.get(leftIndex).compareBy(field, right.get(rightIndex)) <= 0) {
                merged.add(left.get(leftIndex++));
            } else {
                merged.add(right.get(rightIndex++));
            }
        }
        while (leftIndex < left.size()) {
            merged.add(left.get(leftIndex++));
        }
        while (rightIndex < right.size()) {
            merged.add(right.get(rightIndex++));
        }
        return merged;
    }
}
