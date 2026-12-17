package edu.whu.minispring.demo.venue;

import java.util.ArrayList;
import java.util.List;

public final class VenueStore {
    private final List<String> records = new ArrayList<>();

    void save(String record) {
        records.add(record);
    }

    public int count() {
        return records.size();
    }

    public List<String> records() {
        return List.copyOf(records);
    }
}

