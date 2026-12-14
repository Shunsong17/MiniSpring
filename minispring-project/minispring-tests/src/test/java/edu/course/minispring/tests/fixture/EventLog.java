package edu.course.minispring.tests.fixture;

import java.util.ArrayList;
import java.util.List;

/**
 * 可观察的事件记录器：用列表替代 System.out.println，断言才可稳定复现（任务书第七章）。
 */
public final class EventLog {

    private static final List<String> EVENTS = new ArrayList<>();

    private EventLog() {
    }

    public static void record(String event) {
        EVENTS.add(event);
    }

    public static List<String> snapshot() {
        return List.copyOf(EVENTS);
    }

    public static void clear() {
        EVENTS.clear();
    }
}
