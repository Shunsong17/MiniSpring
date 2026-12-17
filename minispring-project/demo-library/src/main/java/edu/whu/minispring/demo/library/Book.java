package edu.whu.minispring.demo.library;

import java.util.Objects;
import java.util.function.IntSupplier;

public final class Book {
    private final String id;
    private BookState state;

    public Book(String id, BookState state) {
        this.id = Objects.requireNonNull(id);
        this.state = Objects.requireNonNull(state);
    }

    public String id() {
        return id;
    }

    public BookState state() {
        return state;
    }

    // 先由状态对象判断能否借阅，借期计算成功后才提交状态变化。
    int borrow(IntSupplier calculateDays) {
        BookState next = state.onBorrow();
        int days = calculateDays.getAsInt();
        state = next;
        return days;
    }

    void returnBook() {
        state = state.onReturn();
    }
}

