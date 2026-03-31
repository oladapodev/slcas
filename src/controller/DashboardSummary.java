package controller;

public class DashboardSummary {
    private final int totalTitles;
    private final int totalCopies;
    private final int availableCopies;
    private final int registeredUsers;
    private final int activeLoans;
    private final int overdueLoans;

    public DashboardSummary(int totalTitles, int totalCopies, int availableCopies,
            int registeredUsers, int activeLoans, int overdueLoans) {
        this.totalTitles = totalTitles;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
        this.registeredUsers = registeredUsers;
        this.activeLoans = activeLoans;
        this.overdueLoans = overdueLoans;
    }

    public int getTotalTitles() {
        return totalTitles;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public int getRegisteredUsers() {
        return registeredUsers;
    }

    public int getActiveLoans() {
        return activeLoans;
    }

    public int getOverdueLoans() {
        return overdueLoans;
    }
}
