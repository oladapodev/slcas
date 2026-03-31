package controller;

import java.util.ArrayList;
import java.util.List;
import model.LibraryItem;
import model.SearchField;
import model.SearchMode;
import model.SortField;

public class SearchEngine {
    public SearchResult search(List<LibraryItem> items, String query, SearchField field, SearchMode mode,
            boolean sorted, SortField currentSortField) {
        String normalized = normalize(query);
        if (normalized.isEmpty()) {
            return SearchResult.failure("Enter a search term first.");
        }
        return switch (mode) {
            case LINEAR -> SearchResult.success(
                    "Linear search completed.",
                    linearSearch(items, normalized, field)
            );
            case RECURSIVE -> SearchResult.success(
                    "Recursive search completed.",
                    recursiveSearch(items, normalized, field, 0, new ArrayList<>())
            );
            case BINARY -> binarySearch(items, normalized, field, sorted, currentSortField);
        };
    }

    private SearchResult binarySearch(List<LibraryItem> items, String query, SearchField field,
            boolean sorted, SortField currentSortField) {
        if (field == SearchField.TYPE) {
            return SearchResult.failure("Binary search is not available for item type lookups.");
        }
        SortField requiredSort = field == SearchField.TITLE ? SortField.TITLE : SortField.AUTHOR;
        if (!sorted || currentSortField != requiredSort) {
            return SearchResult.failure(
                    "Binary search requires the catalogue to already be sorted by " + requiredSort.getLabel() + "."
            );
        }
        int low = 0;
        int high = items.size() - 1;
        int foundIndex = -1;
        while (low <= high) {
            int mid = (low + high) / 2;
            String key = getComparableValue(items.get(mid), field);
            int comparison = compareForBinary(key, query);
            if (comparison == 0 && key.startsWith(query)) {
                foundIndex = mid;
                break;
            }
            if (comparison < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        if (foundIndex < 0) {
            return SearchResult.success("Binary search completed. No matches found.", List.of());
        }
        ArrayList<LibraryItem> matches = new ArrayList<>();
        int left = foundIndex;
        while (left >= 0 && getComparableValue(items.get(left), field).startsWith(query)) {
            left--;
        }
        int right = foundIndex;
        while (right < items.size() && getComparableValue(items.get(right), field).startsWith(query)) {
            right++;
        }
        for (int index = left + 1; index < right; index++) {
            matches.add(items.get(index));
        }
        return SearchResult.success("Binary search completed.", matches);
    }

    private List<LibraryItem> linearSearch(List<LibraryItem> items, String query, SearchField field) {
        ArrayList<LibraryItem> results = new ArrayList<>();
        for (LibraryItem item : items) {
            if (item.matchesQuery(field, query)) {
                results.add(item);
            }
        }
        return results;
    }

    private List<LibraryItem> recursiveSearch(List<LibraryItem> items, String query, SearchField field,
            int index, List<LibraryItem> matches) {
        if (index >= items.size()) {
            return matches;
        }
        LibraryItem item = items.get(index);
        if (item.matchesQuery(field, query)) {
            matches.add(item);
        }
        return recursiveSearch(items, query, field, index + 1, matches);
    }

    private int compareForBinary(String catalogueValue, String query) {
        int length = Math.min(catalogueValue.length(), query.length());
        String left = catalogueValue.substring(0, length);
        String right = query.substring(0, length);
        int comparison = left.compareTo(right);
        if (comparison != 0) {
            return comparison;
        }
        if (catalogueValue.startsWith(query)) {
            return 0;
        }
        return catalogueValue.compareTo(query);
    }

    private String getComparableValue(LibraryItem item, SearchField field) {
        return normalize(field == SearchField.TITLE ? item.getTitle() : item.getContributor());
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }
}
