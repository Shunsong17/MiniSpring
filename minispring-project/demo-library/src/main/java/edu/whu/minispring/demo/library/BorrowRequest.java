package edu.whu.minispring.demo.library;

import java.util.Objects;

public record BorrowRequest(String borrowerId, Role role, String bookId) {
    public enum Role { STUDENT, TEACHER }

    public BorrowRequest {
        Objects.requireNonNull(borrowerId);
        Objects.requireNonNull(role);
        Objects.requireNonNull(bookId);
    }
}

