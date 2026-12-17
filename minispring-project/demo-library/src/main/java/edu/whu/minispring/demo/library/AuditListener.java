package edu.whu.minispring.demo.library;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class AuditListener implements Consumer<BorrowSucceededEvent> {
    private final List<BorrowSucceededEvent> events = new ArrayList<>();

    @Override
    public void accept(BorrowSucceededEvent event) {
        events.add(event);
    }

    public List<BorrowSucceededEvent> events() {
        return List.copyOf(events);
    }
}

