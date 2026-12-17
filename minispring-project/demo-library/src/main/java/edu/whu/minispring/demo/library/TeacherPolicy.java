package edu.whu.minispring.demo.library;

public final class TeacherPolicy implements BorrowPolicy {
    @Override
    public int loanDays() {
        return 30;
    }
}

