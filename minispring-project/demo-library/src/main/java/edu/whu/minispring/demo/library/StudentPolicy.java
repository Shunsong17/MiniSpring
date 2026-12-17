package edu.whu.minispring.demo.library;

public final class StudentPolicy implements BorrowPolicy {
    @Override
    public int loanDays() {
        return 14;
    }
}

