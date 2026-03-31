package controller;

import java.util.List;
import model.LibraryItem;

public final class SearchResult {
    private final boolean success;
    private final String message;
    private final List<LibraryItem> payload;

    private SearchResult(boolean success, String message, List<LibraryItem> payload) {
        this.success = success;
        this.message = message;
        this.payload = payload;
    }

    public static SearchResult success(String message, List<LibraryItem> payload) {
        return new SearchResult(true, message, payload);
    }

    public static SearchResult failure(String message) {
        return new SearchResult(false, message, List.of());
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public List<LibraryItem> getPayload() {
        return payload;
    }
}
