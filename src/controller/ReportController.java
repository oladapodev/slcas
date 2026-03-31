package controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.BorrowRecord;
import model.LibraryDatabase;
import model.LibraryItem;
import model.UserAccount;

public class ReportController {
    public DashboardSummary getSummary(LibraryDatabase database, LocalDate referenceDate) {
        int totalTitles = database.getItems().size();
        int totalCopies = 0;
        int availableCopies = 0;
        for (LibraryItem item : database.getItems()) {
            totalCopies += item.getTotalCopies();
            availableCopies += item.getAvailableCopies();
        }
        int activeLoans = 0;
        int overdueLoans = 0;
        for (BorrowRecord record : database.getTransactions()) {
            if (record.isActive()) {
                activeLoans++;
            }
            if (record.isOverdue(referenceDate)) {
                overdueLoans++;
            }
        }
        return new DashboardSummary(
                totalTitles,
                totalCopies,
                availableCopies,
                database.getUsers().size(),
                activeLoans,
                overdueLoans
        );
    }

    public List<LibraryItem> getMostBorrowedItems(LibraryDatabase database, int limit) {
        ArrayList<LibraryItem> items = new ArrayList<>(database.getItems());
        items.sort((left, right) -> Integer.compare(right.getBorrowCount(), left.getBorrowCount()));
        if (items.size() > limit) {
            return new ArrayList<>(items.subList(0, limit));
        }
        return items;
    }

    public List<UserAccount> getUsersWithOverdueItems(LibraryDatabase database, LocalDate referenceDate) {
        ArrayList<UserAccount> users = new ArrayList<>();
        for (UserAccount user : database.getUsers()) {
            if (hasOverdueItems(user, database.getTransactions(), referenceDate)) {
                users.add(user);
            }
        }
        return users;
    }

    public Map<String, Integer> getCategoryDistribution(LibraryDatabase database) {
        return recursiveCategoryCount(database.getItems(), 0, new LinkedHashMap<>());
    }

    public String buildMarkdownReport(LibraryDatabase database, LocalDate referenceDate) {
        DashboardSummary summary = getSummary(database, referenceDate);
        StringBuilder builder = new StringBuilder();
        builder.append("# SLCAS Generated Report\n\n");
        builder.append("Generated on ").append(referenceDate).append(".\n\n");
        builder.append("## Summary\n\n");
        builder.append("- Total titles: ").append(summary.getTotalTitles()).append("\n");
        builder.append("- Total copies: ").append(summary.getTotalCopies()).append("\n");
        builder.append("- Available copies: ").append(summary.getAvailableCopies()).append("\n");
        builder.append("- Registered users: ").append(summary.getRegisteredUsers()).append("\n");
        builder.append("- Active loans: ").append(summary.getActiveLoans()).append("\n");
        builder.append("- Overdue loans: ").append(summary.getOverdueLoans()).append("\n\n");
        builder.append("## Most Borrowed Items\n\n");
        for (LibraryItem item : getMostBorrowedItems(database, 5)) {
            builder.append("- ").append(item.getTitle())
                    .append(" (").append(item.getBorrowCount()).append(" borrows)\n");
        }
        builder.append("\n## Users With Overdue Items\n\n");
        List<UserAccount> overdueUsers = getUsersWithOverdueItems(database, referenceDate);
        if (overdueUsers.isEmpty()) {
            builder.append("- None\n");
        } else {
            for (UserAccount user : overdueUsers) {
                builder.append("- ").append(user.getName()).append(" <").append(user.getEmail()).append(">\n");
            }
        }
        builder.append("\n## Category Distribution\n\n");
        for (Map.Entry<String, Integer> entry : getCategoryDistribution(database).entrySet()) {
            builder.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        return builder.toString();
    }

    private boolean hasOverdueItems(UserAccount user, List<BorrowRecord> records, LocalDate referenceDate) {
        for (BorrowRecord record : records) {
            if (record.getUserId().equals(user.getId()) && record.isOverdue(referenceDate)) {
                return true;
            }
        }
        return false;
    }

    private Map<String, Integer> recursiveCategoryCount(List<LibraryItem> items, int index, Map<String, Integer> counts) {
        if (index >= items.size()) {
            return counts;
        }
        LibraryItem item = items.get(index);
        counts.put(item.getCategory(), counts.getOrDefault(item.getCategory(), 0) + 1);
        return recursiveCategoryCount(items, index + 1, counts);
    }
}
