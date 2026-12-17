package edu.whu.minispring.demo.library;

import java.util.ArrayList;
import java.util.List;

public final class BorrowRecordStore {
    private final List<BorrowRecord> records = new ArrayList<>();

    void save(BorrowRecord record) {
        records.add(record);
    }

    public List<BorrowRecord> records() {
        return List.copyOf(records);
    }
}

