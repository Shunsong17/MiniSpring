package edu.whu.minispring.demo.library;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

/** 由装配入口显式订阅，同一监听器实例只注册一次。 */
public final class BorrowEventPublisher {
    private final Set<Consumer<BorrowSucceededEvent>> listeners = new LinkedHashSet<>();

    public void addListener(Consumer<BorrowSucceededEvent> listener) {
        listeners.add(listener);
    }

    void publish(BorrowSucceededEvent event) {
        for (var listener : listeners) {
            listener.accept(event);
        }
    }
}

