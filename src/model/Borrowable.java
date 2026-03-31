package model;

import java.time.LocalDate;

public interface Borrowable {
    BorrowRecord borrow(UserAccount user, LocalDate borrowDate, int loanDays);

    boolean returnItem(UserAccount user, LocalDate returnDate);

    void reserve(String userId);

    boolean isAvailable();
}
