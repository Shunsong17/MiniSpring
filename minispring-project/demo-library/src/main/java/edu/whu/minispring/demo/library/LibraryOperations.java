package edu.whu.minispring.demo.library;

public interface LibraryOperations {
    BorrowRecord borrow(BorrowRequest request);

    void returnBook(String bookId);
}

