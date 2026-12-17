package edu.whu.minispring.demo.library;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static edu.whu.minispring.demo.library.BorrowRequest.Role.*;
import static org.junit.jupiter.api.Assertions.*;

/** T16，额外订阅者在同一调用栈中核查事件发生时的业务数据。 */
class BorrowEventTest {
    @Test
    void publishesAfterSavingAndBeforeReturning() {
        var email = new EmailNoticeSender();
        var app = new LibraryFixture(email);
        var expected = new BorrowRecord("T7", "B2", 30);
        var observations = new ArrayList<BorrowSucceededEvent>();
        var caller = Thread.currentThread();
        app.publisher.addListener(event -> {
            assertSame(caller, Thread.currentThread());
            assertSame(BookState.BORROWED, app.catalog.get("B2").state());
            assertEquals(List.of(expected), app.records.records());
            observations.add(event);
        });

        var record = app.service.borrow(new BorrowRequest("T7", TEACHER, "B2"));

        assertEquals(expected, record);
        assertEquals(List.of(new BorrowSucceededEvent(expected)), observations);
        assertEquals(observations, app.published);
        assertEquals(observations, app.audit.events());
        assertSame(observations.getFirst(), app.audit.events().getFirst());
        assertEquals(List.of(new EmailNoticeSender.Email("T7", "借阅成功:B2:借期30天")), email.sent());
    }

    @Test
    void eachSubscriberRunsOnceEvenIfRegisteredTwice() {
        var email = new EmailNoticeSender();
        var app = new LibraryFixture(email);
        app.publisher.addListener(app.notice);
        app.publisher.addListener(app.audit);
        var anotherAudit = new AuditListener();
        app.publisher.addListener(anotherAudit);

        app.service.borrow(new BorrowRequest("S9", STUDENT, "B1"));

        assertEquals(1, app.published.size());
        assertEquals(app.published, app.audit.events());
        assertEquals(app.published, anotherAudit.events());
        assertEquals(List.of(new EmailNoticeSender.Email("S9", "借阅成功:B1:借期14天")), email.sent());
    }
}
