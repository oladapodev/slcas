package controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.BorrowRecord;
import model.LibraryDatabase;
import model.LibraryItem;
import model.UserAccount;

public class BorrowController {
    public ActionResult<BorrowRecord> borrowItem(LibraryDatabase database, String userId, String itemId,
            LocalDate borrowDate, int loanDays) {
        UserAccount user = findUser(database, userId);
        if (user == null) {
            return ActionResult.failure("User account could not be found.");
        }
        LibraryItem item = findItem(database, itemId);
        if (item == null) {
            return ActionResult.failure("Library item could not be found.");
        }
        if (!item.isAvailable()) {
            return ActionResult.failure("No copies are currently available. You can add the user to the reservation queue.");
        }
        List<String> queueSnapshot = item.getReservationQueueSnapshot();
        if (!queueSnapshot.isEmpty() && !queueSnapshot.get(0).equals(userId)) {
            return ActionResult.failure("This item is reserved for the next user in the waitlist.");
        }
        if (!queueSnapshot.isEmpty() && queueSnapshot.get(0).equals(userId)) {
            item.pollNextReservation();
        }
        BorrowRecord record = item.borrow(user, borrowDate, loanDays);
        user.registerBorrowRecord(record.getRecordId());
        database.getTransactions().add(record);
        return ActionResult.success("Borrow completed successfully.", record);
    }

    public ActionResult<BorrowRecord> returnItem(LibraryDatabase database, String recordId, LocalDate returnDate) {
        BorrowRecord record = findRecord(database, recordId);
        if (record == null) {
            return ActionResult.failure("Borrow record could not be found.");
        }
        if (!record.isActive()) {
            return ActionResult.failure("This item has already been returned.");
        }
        UserAccount user = findUser(database, record.getUserId());
        LibraryItem item = findItem(database, record.getItemId());
        if (user == null || item == null) {
            return ActionResult.failure("The linked user or item could not be resolved.");
        }
        item.returnItem(user, returnDate);
        record.close(returnDate);
        user.completeBorrowRecord(recordId);
        List<String> queueSnapshot = item.getReservationQueueSnapshot();
        String nextReservedUserId = queueSnapshot.isEmpty() ? null : queueSnapshot.get(0);
        String message = nextReservedUserId == null
                ? "Return completed successfully."
                : "Return completed. Reserved user " + nextReservedUserId + " is now first in line.";
        return ActionResult.success(message, record);
    }

    public ActionResult<LibraryItem> reserveItem(LibraryDatabase database, String userId, String itemId) {
        UserAccount user = findUser(database, userId);
        if (user == null) {
            return ActionResult.failure("User account could not be found.");
        }
        LibraryItem item = findItem(database, itemId);
        if (item == null) {
            return ActionResult.failure("Library item could not be found.");
        }
        if (item.isAvailable()) {
            return ActionResult.failure("This item is available right now, so it does not need a reservation queue.");
        }
        if (item.getReservationQueueSnapshot().contains(userId)) {
            return ActionResult.failure("This user is already in the reservation queue.");
        }
        item.reserve(userId);
        return ActionResult.success("User added to the reservation queue.", item);
    }

    public List<BorrowRecord> refreshOverdueStatuses(LibraryDatabase database, LocalDate referenceDate) {
        ArrayList<BorrowRecord> overdueRecords = new ArrayList<>();
        for (BorrowRecord record : database.getTransactions()) {
            record.refreshStatus(referenceDate);
            if (record.isOverdue(referenceDate)) {
                overdueRecords.add(record);
            }
        }
        return overdueRecords;
    }

    private UserAccount findUser(LibraryDatabase database, String userId) {
        for (UserAccount user : database.getUsers()) {
            if (user.getId().equals(userId)) {
                return user;
            }
        }
        return null;
    }

    private LibraryItem findItem(LibraryDatabase database, String itemId) {
        for (LibraryItem item : database.getItems()) {
            if (item.getId().equals(itemId)) {
                return item;
            }
        }
        return null;
    }

    private BorrowRecord findRecord(LibraryDatabase database, String recordId) {
        for (BorrowRecord record : database.getTransactions()) {
            if (record.getRecordId().equals(recordId)) {
                return record;
            }
        }
        return null;
    }
}
