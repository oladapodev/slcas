package controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.AdminAction;
import model.AdminActionType;
import model.Book;
import model.BorrowRecord;
import model.BorrowStatus;
import model.ItemType;
import model.Journal;
import model.LibraryDatabase;
import model.LibraryItem;
import model.Magazine;
import model.SearchField;
import model.SearchMode;
import model.SortAlgorithm;
import model.SortField;
import model.UserAccount;
import model.UserRole;
import utils.FileHandler;
import utils.IDGenerator;

public class LibraryManager {
    private static final int DEFAULT_LOAN_DAYS = 14;

    private final LibraryDatabase database;
    private final BorrowController borrowController;
    private final SearchEngine searchEngine;
    private final SortEngine sortEngine;
    private final ReportController reportController;
    private FileHandler fileHandler;

    public LibraryManager(Path dataDirectory) {
        this.database = new LibraryDatabase();
        this.borrowController = new BorrowController();
        this.searchEngine = new SearchEngine();
        this.sortEngine = new SortEngine();
        this.reportController = new ReportController();
        this.fileHandler = new FileHandler(dataDirectory);
    }

    public ActionResult<Void> initialize() {
        try {
            FileHandler.LoadedState loadedState = fileHandler.loadDatabase();
            database.getItems().clear();
            database.getItems().addAll(loadedState.getItems());
            database.getUsers().clear();
            database.getUsers().addAll(loadedState.getUsers());
            database.getTransactions().clear();
            database.getTransactions().addAll(loadedState.getTransactions());
            database.setSorted(loadedState.isSorted());
            database.setCurrentSortField(loadedState.getCurrentSortField());
            database.setCurrentSortAlgorithm(loadedState.getCurrentSortAlgorithm());
            refreshOverdues();
            if (database.getItems().isEmpty() && database.getUsers().isEmpty()) {
                seedSampleData();
                sortItems(SortField.TITLE, SortAlgorithm.MERGE_SORT);
                saveData();
                return ActionResult.success("Sample library data created.", null);
            }
            refreshCache();
            return ActionResult.success("Library data loaded successfully.", null);
        } catch (Exception exception) {
            database.getItems().clear();
            database.getUsers().clear();
            database.getTransactions().clear();
            database.getAdminUndoStack().clear();
            seedSampleData();
            sortItems(SortField.TITLE, SortAlgorithm.MERGE_SORT);
            try {
                saveData();
            } catch (IOException ignored) {
                return ActionResult.failure("Data files were invalid and the fallback seed could not be saved.");
            }
            return ActionResult.success(
                    "Data files were invalid. Sample data has been restored instead.",
                    null
            );
        }
    }

    public List<LibraryItem> getItems() {
        return new ArrayList<>(database.getItems());
    }

    public List<UserAccount> getUsers() {
        return new ArrayList<>(database.getUsers());
    }

    public List<BorrowRecord> getTransactions() {
        return new ArrayList<>(database.getTransactions());
    }

    public List<BorrowRecord> getActiveTransactions() {
        ArrayList<BorrowRecord> active = new ArrayList<>();
        for (BorrowRecord record : database.getTransactions()) {
            if (record.isActive()) {
                active.add(record.copy());
            }
        }
        return active;
    }

    public DashboardSummary getDashboardSummary() {
        refreshOverdues();
        return reportController.getSummary(database, LocalDate.now());
    }

    public List<LibraryItem> getMostBorrowedItems(int limit) {
        return reportController.getMostBorrowedItems(database, limit);
    }

    public List<UserAccount> getUsersWithOverdueItems() {
        refreshOverdues();
        return reportController.getUsersWithOverdueItems(database, LocalDate.now());
    }

    public Map<String, Integer> getCategoryDistribution() {
        return reportController.getCategoryDistribution(database);
    }

    public List<LibraryItem> getMostAccessedItems() {
        refreshCache();
        return database.getCacheSnapshot();
    }

    public SortField getCurrentSortField() {
        return database.getCurrentSortField();
    }

    public SortAlgorithm getCurrentSortAlgorithm() {
        return database.getCurrentSortAlgorithm();
    }

    public SearchResult searchItems(String query, SearchField field, SearchMode mode) {
        SearchResult result = searchEngine.search(
                database.getItems(),
                query,
                field,
                mode,
                database.isSorted(),
                database.getCurrentSortField()
        );
        if (result.isSuccess()) {
            touchItems(result.getPayload());
        }
        return result;
    }

    public ActionResult<List<LibraryItem>> sortItems(SortField field, SortAlgorithm algorithm) {
        sortEngine.sort(database.getItems(), field, algorithm);
        database.setCurrentSortField(field);
        database.setCurrentSortAlgorithm(algorithm);
        database.setSorted(true);
        try {
            saveData();
        } catch (IOException exception) {
            return ActionResult.failure("Items were sorted, but the updated order could not be saved.");
        }
        return ActionResult.success("Items sorted using " + algorithm.getLabel() + ".", getItems());
    }

    public ActionResult<LibraryItem> addItem(LibraryItem item) {
        if (item == null) {
            return ActionResult.failure("Provide a valid item before adding.");
        }
        if (!validateItem(item)) {
            return ActionResult.failure("Item details are incomplete or invalid.");
        }
        database.getItems().add(item);
        int index = database.getItems().size() - 1;
        database.getAdminUndoStack().push(new AdminAction(
                AdminActionType.ADD_ITEM,
                item.getId(),
                index,
                null,
                item.copy().toMap()
        ));
        database.setSorted(false);
        refreshCache();
        return persist("Item added successfully.", item);
    }

    public ActionResult<LibraryItem> updateItem(LibraryItem updatedItem) {
        int index = findItemIndex(updatedItem.getId());
        if (index < 0) {
            return ActionResult.failure("Item could not be found.");
        }
        if (!validateItem(updatedItem)) {
            return ActionResult.failure("Item details are incomplete or invalid.");
        }
        LibraryItem existing = database.getItems().get(index);
        int borrowedCopies = existing.getTotalCopies() - existing.getAvailableCopies();
        if (updatedItem.getTotalCopies() < borrowedCopies) {
            return ActionResult.failure("Total copies cannot be lower than the number of borrowed copies.");
        }
        LibraryItem before = existing.copy();
        updatedItem.setAvailability(updatedItem.getTotalCopies() - borrowedCopies);
        updatedItem.setBorrowCount(existing.getBorrowCount());
        updatedItem.setAccessCount(existing.getAccessCount());
        updatedItem.replaceReservationQueue(existing.getReservationQueueSnapshot());
        database.getItems().set(index, updatedItem);
        database.getAdminUndoStack().push(new AdminAction(
                AdminActionType.EDIT_ITEM,
                updatedItem.getId(),
                index,
                before.toMap(),
                updatedItem.copy().toMap()
        ));
        database.setSorted(false);
        refreshCache();
        return persist("Item updated successfully.", updatedItem);
    }

    public ActionResult<LibraryItem> deleteItem(String itemId) {
        int index = findItemIndex(itemId);
        if (index < 0) {
            return ActionResult.failure("Item could not be found.");
        }
        LibraryItem item = database.getItems().get(index);
        if (item.getAvailableCopies() != item.getTotalCopies()) {
            return ActionResult.failure("Borrowed items cannot be deleted until all copies are returned.");
        }
        database.getItems().remove(index);
        database.getAdminUndoStack().push(new AdminAction(
                AdminActionType.DELETE_ITEM,
                item.getId(),
                index,
                item.copy().toMap(),
                null
        ));
        database.setSorted(false);
        refreshCache();
        return persist("Item deleted successfully.", item);
    }

    public ActionResult<UserAccount> addUser(UserAccount user) {
        if (!validateUser(user)) {
            return ActionResult.failure("User details are incomplete or invalid.");
        }
        database.getUsers().add(user);
        int index = database.getUsers().size() - 1;
        database.getAdminUndoStack().push(new AdminAction(
                AdminActionType.ADD_USER,
                user.getId(),
                index,
                null,
                user.copy().toMap()
        ));
        return persist("User added successfully.", user);
    }

    public ActionResult<UserAccount> updateUser(UserAccount updatedUser) {
        int index = findUserIndex(updatedUser.getId());
        if (index < 0) {
            return ActionResult.failure("User could not be found.");
        }
        if (!validateUser(updatedUser)) {
            return ActionResult.failure("User details are incomplete or invalid.");
        }
        UserAccount existing = database.getUsers().get(index);
        UserAccount before = existing.copy();
        UserAccount replacement = updatedUser.copy();
        for (String activeRecordId : existing.getActiveLoanRecordIds()) {
            replacement.registerBorrowRecord(activeRecordId);
        }
        for (String historyRecordId : existing.getBorrowingHistoryIds()) {
            if (!replacement.getBorrowingHistoryIds().contains(historyRecordId)) {
                replacement.completeBorrowRecord(historyRecordId);
            }
        }
        database.getUsers().set(index, replacement);
        database.getAdminUndoStack().push(new AdminAction(
                AdminActionType.EDIT_USER,
                replacement.getId(),
                index,
                before.toMap(),
                replacement.copy().toMap()
        ));
        return persist("User updated successfully.", replacement);
    }

    public ActionResult<UserAccount> deleteUser(String userId) {
        int index = findUserIndex(userId);
        if (index < 0) {
            return ActionResult.failure("User could not be found.");
        }
        UserAccount user = database.getUsers().get(index);
        if (!user.getActiveLoanRecordIds().isEmpty()) {
            return ActionResult.failure("Users with active loans cannot be deleted.");
        }
        database.getUsers().remove(index);
        database.getAdminUndoStack().push(new AdminAction(
                AdminActionType.DELETE_USER,
                user.getId(),
                index,
                user.copy().toMap(),
                null
        ));
        return persist("User deleted successfully.", user);
    }

    public ActionResult<Void> undoLastAdminAction() {
        if (database.getAdminUndoStack().isEmpty()) {
            return ActionResult.failure("There is no admin action to undo.");
        }
        AdminAction action = database.getAdminUndoStack().pop();
        switch (action.getType()) {
            case ADD_ITEM -> removeItemById(action.getTargetId());
            case DELETE_ITEM -> restoreItem(action.getBeforeState(), action.getTargetIndex());
            case EDIT_ITEM -> restoreItem(action.getBeforeState(), action.getTargetIndex());
            case ADD_USER -> removeUserById(action.getTargetId());
            case DELETE_USER -> restoreUser(action.getBeforeState(), action.getTargetIndex());
            case EDIT_USER -> restoreUser(action.getBeforeState(), action.getTargetIndex());
        }
        if (action.getType() == AdminActionType.ADD_ITEM
                || action.getType() == AdminActionType.DELETE_ITEM
                || action.getType() == AdminActionType.EDIT_ITEM) {
            database.setSorted(false);
        }
        try {
            saveData();
        } catch (IOException exception) {
            return ActionResult.failure("Undo completed in memory, but the restored state could not be saved.");
        }
        refreshCache();
        return ActionResult.success("Last admin action has been undone.", null);
    }

    public ActionResult<BorrowRecord> borrowItem(String userId, String itemId) {
        ActionResult<BorrowRecord> result = borrowController.borrowItem(
                database,
                userId,
                itemId,
                LocalDate.now(),
                DEFAULT_LOAN_DAYS
        );
        if (result.isSuccess()) {
            touchItem(itemId);
            try {
                saveData();
            } catch (IOException exception) {
                return ActionResult.failure("Borrow succeeded, but the updated data could not be saved.");
            }
        }
        return result;
    }

    public ActionResult<BorrowRecord> returnItem(String recordId) {
        ActionResult<BorrowRecord> result = borrowController.returnItem(database, recordId, LocalDate.now());
        if (result.isSuccess()) {
            touchItem(result.getPayload().getItemId());
            try {
                saveData();
            } catch (IOException exception) {
                return ActionResult.failure("Return succeeded, but the updated data could not be saved.");
            }
        }
        return result;
    }

    public ActionResult<LibraryItem> reserveItem(String userId, String itemId) {
        ActionResult<LibraryItem> result = borrowController.reserveItem(database, userId, itemId);
        if (result.isSuccess()) {
            try {
                saveData();
            } catch (IOException exception) {
                return ActionResult.failure("Reservation succeeded, but the updated queue could not be saved.");
            }
        }
        return result;
    }

    public void markItemViewed(String itemId) {
        touchItem(itemId);
    }

    public ActionResult<Void> importData(Path directory) {
        if (directory == null || !Files.isDirectory(directory)) {
            return ActionResult.failure("Choose a valid folder that contains the JSON data files.");
        }
        if (!Files.exists(directory.resolve("items.json"))
                || !Files.exists(directory.resolve("users.json"))
                || !Files.exists(directory.resolve("transactions.json"))) {
            return ActionResult.failure("The selected folder must contain items.json, users.json, and transactions.json.");
        }
        try {
            FileHandler.LoadedState loadedState = new FileHandler(directory).loadDatabase();
            database.getItems().clear();
            database.getItems().addAll(loadedState.getItems());
            database.getUsers().clear();
            database.getUsers().addAll(loadedState.getUsers());
            database.getTransactions().clear();
            database.getTransactions().addAll(loadedState.getTransactions());
            database.setSorted(loadedState.isSorted());
            database.setCurrentSortField(loadedState.getCurrentSortField());
            database.setCurrentSortAlgorithm(loadedState.getCurrentSortAlgorithm());
            refreshOverdues();
            refreshCache();
            saveData();
            return ActionResult.success("Data imported successfully.", null);
        } catch (Exception exception) {
            return ActionResult.failure("The selected folder could not be imported.");
        }
    }

    public ActionResult<Void> exportData(Path directory) {
        if (directory == null) {
            return ActionResult.failure("Choose a destination folder first.");
        }
        try {
            FileHandler exportHandler = new FileHandler(directory);
            exportHandler.saveDatabase(database);
            return ActionResult.success("Data exported successfully.", null);
        } catch (IOException exception) {
            return ActionResult.failure("Data export failed.");
        }
    }

    public ActionResult<Path> exportReport(Path path) {
        if (path == null) {
            return ActionResult.failure("Choose a destination file first.");
        }
        try {
            String report = reportController.buildMarkdownReport(database, LocalDate.now());
            fileHandler.writeTextFile(path, report);
            return ActionResult.success("Report exported successfully.", path);
        } catch (IOException exception) {
            return ActionResult.failure("Report export failed.");
        }
    }

    public String getGeneratedReport() {
        refreshOverdues();
        return reportController.buildMarkdownReport(database, LocalDate.now());
    }

    public LibraryItem buildItem(ItemType type, String id, String title, String contributor,
            int year, String category, int totalCopies, Map<String, String> specifics) {
        return switch (type) {
            case BOOK -> new Book(
                    id,
                    title,
                    year,
                    category,
                    totalCopies,
                    totalCopies,
                    0,
                    0,
                    List.of(),
                    contributor,
                    specifics.getOrDefault("isbn", ""),
                    specifics.getOrDefault("genre", "")
            );
            case MAGAZINE -> new Magazine(
                    id,
                    title,
                    year,
                    category,
                    totalCopies,
                    totalCopies,
                    0,
                    0,
                    List.of(),
                    specifics.getOrDefault("publisher", contributor),
                    specifics.getOrDefault("issueNumber", ""),
                    specifics.getOrDefault("month", "")
            );
            case JOURNAL -> new Journal(
                    id,
                    title,
                    year,
                    category,
                    totalCopies,
                    totalCopies,
                    0,
                    0,
                    List.of(),
                    contributor,
                    specifics.getOrDefault("volume", ""),
                    specifics.getOrDefault("issueNumber", ""),
                    specifics.getOrDefault("doi", "")
            );
        };
    }

    public UserAccount buildUser(String id, String name, String email, UserRole role) {
        return new UserAccount(id, name, email, role, List.of(), List.of());
    }

    public String nextItemId(ItemType type) {
        return IDGenerator.next(type.name().substring(0, 3));
    }

    public String nextUserId() {
        return IDGenerator.next("USR");
    }

    public int getOverdueCount() {
        refreshOverdues();
        int count = 0;
        for (BorrowRecord record : database.getTransactions()) {
            if (record.getStatus() == BorrowStatus.OVERDUE) {
                count++;
            }
        }
        return count;
    }

    public LibraryItem findItemById(String itemId) {
        int index = findItemIndex(itemId);
        return index < 0 ? null : database.getItems().get(index);
    }

    public UserAccount findUserById(String userId) {
        int index = findUserIndex(userId);
        return index < 0 ? null : database.getUsers().get(index);
    }

    public BorrowRecord findRecordById(String recordId) {
        for (BorrowRecord record : database.getTransactions()) {
            if (record.getRecordId().equals(recordId)) {
                return record;
            }
        }
        return null;
    }

    private <T> ActionResult<T> persist(String successMessage, T payload) {
        try {
            saveData();
            return ActionResult.success(successMessage, payload);
        } catch (IOException exception) {
            return ActionResult.failure("The change was applied, but the data could not be saved.");
        }
    }

    private void saveData() throws IOException {
        fileHandler.saveDatabase(database);
    }

    private boolean validateItem(LibraryItem item) {
        return item.getTitle() != null
                && !item.getTitle().isBlank()
                && item.getCategory() != null
                && !item.getCategory().isBlank()
                && item.getYear() > 0
                && item.getTotalCopies() > 0
                && item.getContributor() != null
                && !item.getContributor().isBlank();
    }

    private boolean validateUser(UserAccount user) {
        return user != null
                && user.getName() != null
                && !user.getName().isBlank()
                && user.getEmail() != null
                && user.getEmail().contains("@");
    }

    private int findItemIndex(String itemId) {
        for (int index = 0; index < database.getItems().size(); index++) {
            if (database.getItems().get(index).getId().equals(itemId)) {
                return index;
            }
        }
        return -1;
    }

    private int findUserIndex(String userId) {
        for (int index = 0; index < database.getUsers().size(); index++) {
            if (database.getUsers().get(index).getId().equals(userId)) {
                return index;
            }
        }
        return -1;
    }

    private void removeItemById(String itemId) {
        int index = findItemIndex(itemId);
        if (index >= 0) {
            database.getItems().remove(index);
        }
    }

    private void restoreItem(Map<String, Object> itemState, int index) {
        if (itemState == null) {
            return;
        }
        LibraryItem item = LibraryItem.fromMap(new LinkedHashMap<>(itemState));
        int existingIndex = findItemIndex(item.getId());
        if (existingIndex >= 0) {
            database.getItems().set(existingIndex, item);
            return;
        }
        int safeIndex = Math.max(0, Math.min(index, database.getItems().size()));
        database.getItems().add(safeIndex, item);
    }

    private void removeUserById(String userId) {
        int index = findUserIndex(userId);
        if (index >= 0) {
            database.getUsers().remove(index);
        }
    }

    private void restoreUser(Map<String, Object> userState, int index) {
        if (userState == null) {
            return;
        }
        UserAccount user = UserAccount.fromMap(new LinkedHashMap<>(userState));
        int existingIndex = findUserIndex(user.getId());
        if (existingIndex >= 0) {
            database.getUsers().set(existingIndex, user);
            return;
        }
        int safeIndex = Math.max(0, Math.min(index, database.getUsers().size()));
        database.getUsers().add(safeIndex, user);
    }

    private void touchItems(List<LibraryItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        boolean changed = false;
        for (LibraryItem item : items) {
            int index = findItemIndex(item.getId());
            if (index >= 0) {
                database.getItems().get(index).incrementAccessCount();
                changed = true;
            }
        }
        if (changed) {
            refreshCache();
            try {
                saveData();
            } catch (IOException ignored) {
            }
        }
    }

    private void touchItem(String itemId) {
        int index = findItemIndex(itemId);
        if (index < 0) {
            return;
        }
        database.getItems().get(index).incrementAccessCount();
        refreshCache();
        try {
            saveData();
        } catch (IOException ignored) {
        }
    }

    private void refreshCache() {
        database.resetCache();
        ArrayList<LibraryItem> ranked = new ArrayList<>(database.getItems());
        ranked.sort((left, right) -> Integer.compare(right.getAccessCount(), left.getAccessCount()));
        int limit = Math.min(ranked.size(), database.getMostAccessedCache().length);
        for (int index = 0; index < limit; index++) {
            database.getMostAccessedCache()[index] = ranked.get(index);
        }
    }

    private void refreshOverdues() {
        borrowController.refreshOverdueStatuses(database, LocalDate.now());
        try {
            saveData();
        } catch (IOException ignored) {
        }
    }

    private void seedSampleData() {
        database.getItems().clear();
        database.getUsers().clear();
        database.getTransactions().clear();

        Book algorithms = new Book(
                "BOO-ALG-001",
                "Introduction to Algorithms",
                2022,
                "Computer Science",
                4,
                3,
                18,
                44,
                List.of(),
                "Thomas H. Cormen",
                "9780262046305",
                "Algorithms"
        );
        Book cleanCode = new Book(
                "BOO-SWE-002",
                "Clean Code",
                2019,
                "Software Engineering",
                2,
                0,
                14,
                39,
                List.of("USR-STU-002"),
                "Robert C. Martin",
                "9780132350884",
                "Programming Practice"
        );
        Magazine aiMagazine = new Magazine(
                "MAG-AI-001",
                "AI Monthly",
                2026,
                "Technology",
                3,
                2,
                6,
                17,
                List.of(),
                "MIVA Tech Press",
                "18",
                "March"
        );
        Journal dataJournal = new Journal(
                "JOU-DAT-001",
                "Journal of Data Science",
                2025,
                "Research",
                2,
                1,
                9,
                26,
                List.of(),
                "Ada N. Eze",
                "12",
                "2",
                "10.1000/jds.2025.12.2"
        );
        database.getItems().addAll(List.of(algorithms, cleanCode, aiMagazine, dataJournal));

        UserAccount ada = new UserAccount("USR-STU-001", "Ada Obasi", "ada@student.miva.edu",
                UserRole.STUDENT, List.of("REC-CLN-001"), List.of("REC-CLN-001", "REC-ALG-000"));
        UserAccount ife = new UserAccount("USR-STU-002", "Ife Adeyemi", "ife@student.miva.edu",
                UserRole.STUDENT, List.of(), List.of("REC-AIM-001"));
        UserAccount librarian = new UserAccount("USR-STF-001", "Bola Ibrahim", "bola.staff@miva.edu",
                UserRole.STAFF, List.of("REC-JDS-001"), List.of("REC-JDS-001"));
        database.getUsers().addAll(List.of(ada, ife, librarian));

        BorrowRecord cleanCodeLoan = new BorrowRecord(
                "REC-CLN-001",
                cleanCode.getId(),
                ada.getId(),
                LocalDate.now().minusDays(20),
                LocalDate.now().minusDays(6),
                null,
                BorrowStatus.OVERDUE
        );
        BorrowRecord journalLoan = new BorrowRecord(
                "REC-JDS-001",
                dataJournal.getId(),
                librarian.getId(),
                LocalDate.now().minusDays(3),
                LocalDate.now().plusDays(11),
                null,
                BorrowStatus.ACTIVE
        );
        BorrowRecord magazineLoan = new BorrowRecord(
                "REC-AIM-001",
                aiMagazine.getId(),
                ife.getId(),
                LocalDate.now().minusDays(12),
                LocalDate.now().minusDays(2),
                LocalDate.now().minusDays(1),
                BorrowStatus.RETURNED
        );
        database.getTransactions().addAll(List.of(cleanCodeLoan, journalLoan, magazineLoan));
        refreshCache();
    }
}
