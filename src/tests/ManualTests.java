package tests;

import controller.ActionResult;
import controller.LibraryManager;
import controller.SearchResult;
import java.nio.file.Path;
import java.util.Map;
import model.ItemType;
import model.LibraryItem;
import model.SearchField;
import model.SearchMode;
import model.SortAlgorithm;
import model.SortField;
import model.UserRole;

public class ManualTests {
    public static void main(String[] args) {
        LibraryManager manager = new LibraryManager(Path.of("build", "manual-test-data-" + System.nanoTime()));
        manager.initialize();

        assertTrue(manager.getItems().size() >= 4, "Sample data should be available after initialization.");

        SearchResult recursiveResult = manager.searchItems("clean", SearchField.TITLE, SearchMode.RECURSIVE);
        assertTrue(recursiveResult.isSuccess() && !recursiveResult.getPayload().isEmpty(),
                "Recursive title search should find Clean Code.");

        LibraryItem newItem = manager.buildItem(
                ItemType.BOOK,
                manager.nextItemId(ItemType.BOOK),
                "Advanced Data Structures",
                "Grace Okon",
                2024,
                "Computer Science",
                3,
                Map.of("isbn", "9780000000000", "genre", "Algorithms")
        );
        ActionResult<LibraryItem> addItemResult = manager.addItem(newItem);
        assertTrue(addItemResult.isSuccess(), "New items should be added successfully.");

        SearchResult invalidBinarySearch = manager.searchItems("advanced", SearchField.TITLE, SearchMode.BINARY);
        assertTrue(!invalidBinarySearch.isSuccess(),
                "Binary search should fail when the catalogue is no longer known to be sorted.");

        ActionResult<java.util.List<LibraryItem>> sortResult = manager.sortItems(SortField.TITLE, SortAlgorithm.MERGE_SORT);
        assertTrue(sortResult.isSuccess(), "Merge sort should sort the catalogue by title.");

        SearchResult validBinarySearch = manager.searchItems("advanced", SearchField.TITLE, SearchMode.BINARY);
        assertTrue(validBinarySearch.isSuccess() && !validBinarySearch.getPayload().isEmpty(),
                "Binary search should succeed after sorting by title.");

        ActionResult<LibraryItem> reserveResult = manager.reserveItem("USR-STF-001", "BOO-SWE-002");
        assertTrue(reserveResult.isSuccess(), "Unavailable items should accept reservations.");

        ActionResult<?> returnResult = manager.returnItem("REC-CLN-001");
        assertTrue(returnResult.isSuccess(), "Active loans should return successfully.");

        ActionResult<?> queueBorrowResult = manager.borrowItem("USR-STU-002", "BOO-SWE-002");
        assertTrue(queueBorrowResult.isSuccess(), "The first queued user should be able to borrow after return.");

        ActionResult<?> addUserResult = manager.addUser(manager.buildUser(
                manager.nextUserId(), "Test User", "test.user@miva.edu", UserRole.STUDENT));
        assertTrue(addUserResult.isSuccess(), "Adding a user should succeed.");
        ActionResult<Void> undoResult = manager.undoLastAdminAction();
        assertTrue(undoResult.isSuccess(), "Undo should reverse the last admin operation.");

        assertTrue(!manager.getCategoryDistribution().isEmpty(),
                "Category distribution report should not be empty.");

        System.out.println("All manual SLCAS tests passed.");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
