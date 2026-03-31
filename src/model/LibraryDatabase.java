package model;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

public class LibraryDatabase {
    public static final int CACHE_SIZE = 5;

    private final ArrayList<LibraryItem> items;
    private final ArrayList<UserAccount> users;
    private final ArrayList<BorrowRecord> transactions;
    private final Stack<AdminAction> adminUndoStack;
    private final LibraryItem[] mostAccessedCache;
    private SortField currentSortField;
    private SortAlgorithm currentSortAlgorithm;
    private boolean sorted;

    public LibraryDatabase() {
        this.items = new ArrayList<>();
        this.users = new ArrayList<>();
        this.transactions = new ArrayList<>();
        this.adminUndoStack = new Stack<>();
        this.mostAccessedCache = new LibraryItem[CACHE_SIZE];
        this.currentSortField = SortField.TITLE;
        this.currentSortAlgorithm = SortAlgorithm.MERGE_SORT;
        this.sorted = true;
    }

    public ArrayList<LibraryItem> getItems() {
        return items;
    }

    public ArrayList<UserAccount> getUsers() {
        return users;
    }

    public ArrayList<BorrowRecord> getTransactions() {
        return transactions;
    }

    public Stack<AdminAction> getAdminUndoStack() {
        return adminUndoStack;
    }

    public LibraryItem[] getMostAccessedCache() {
        return mostAccessedCache;
    }

    public SortField getCurrentSortField() {
        return currentSortField;
    }

    public void setCurrentSortField(SortField currentSortField) {
        this.currentSortField = currentSortField;
    }

    public SortAlgorithm getCurrentSortAlgorithm() {
        return currentSortAlgorithm;
    }

    public void setCurrentSortAlgorithm(SortAlgorithm currentSortAlgorithm) {
        this.currentSortAlgorithm = currentSortAlgorithm;
    }

    public boolean isSorted() {
        return sorted;
    }

    public void setSorted(boolean sorted) {
        this.sorted = sorted;
    }

    public void resetCache() {
        for (int index = 0; index < mostAccessedCache.length; index++) {
            mostAccessedCache[index] = null;
        }
    }

    public List<LibraryItem> getCacheSnapshot() {
        ArrayList<LibraryItem> snapshot = new ArrayList<>();
        for (LibraryItem item : mostAccessedCache) {
            if (item != null) {
                snapshot.add(item);
            }
        }
        return snapshot;
    }
}
