package edu.whu.minispring.demo.library;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static edu.whu.minispring.demo.library.BookState.*;
import static edu.whu.minispring.demo.library.BorrowRequest.Role.*;
import static org.junit.jupiter.api.Assertions.*;

/** T15，拒绝路径同时覆盖 T16 的无事件要求。 */
class BorrowRulesTest {
    private final EmailNoticeSender email = new EmailNoticeSender();
    private final LibraryFixture app = new LibraryFixture(email);
    private final BorrowRequest student = new BorrowRequest("S1", STUDENT, "B1");
    private final BorrowRequest teacher = new BorrowRequest("T2", TEACHER, "B2");

    @Test
    void l01StudentBorrowsFor14Days() {
        assertSuccess(student, new BorrowRecord("S1", "B1", 14));
    }

    @Test
    void l02TeacherBorrowsAnotherBookFor30Days() {
        assertSuccess(teacher, new BorrowRecord("T2", "B2", 30));
        assertSame(AVAILABLE, app.catalog.get("B1").state());
    }

    private void assertSuccess(BorrowRequest request, BorrowRecord expected) {
        assertSame(AVAILABLE, app.catalog.get(request.bookId()).state());
        assertEquals(expected, app.service.borrow(request));
        assertSame(BORROWED, app.catalog.get(request.bookId()).state());
        assertEquals(List.of(expected), app.records.records());
        assertEquals(List.of(new BorrowSucceededEvent(expected)), app.published);
        assertEquals(app.published, app.audit.events());
        assertEquals(1, email.sent().size());
        assertEquals(expected.borrowerId(), email.sent().getFirst().recipient());
    }

    @Test
    void l03RejectsRepeatLoan() {
        app.service.borrow(student);
        assertRejected("B1", BORROWED, "BORROWED",
                () -> app.service.borrow(new BorrowRequest("T2", TEACHER, "B1")));
    }

    @Test
    void l04RejectsMaintenanceLoan() {
        app.service.borrow(teacher);
        assertRejected("B3", MAINTENANCE, "MAINTENANCE",
                () -> app.service.borrow(new BorrowRequest("S1", STUDENT, "B3")));
    }

    @Test
    void rejectsReturnOfAvailableBook() {
        app.service.borrow(student);
        app.service.returnBook("B1");
        assertRejected("B1", AVAILABLE, "AVAILABLE", () -> app.service.returnBook("B1"));
    }

    @Test
    void rejectsReturnOfMaintenanceBook() {
        app.service.borrow(student);
        assertRejected("B3", MAINTENANCE, "MAINTENANCE", () -> app.service.returnBook("B3"));
    }

    private void assertRejected(String id, BookState state, String reason, Runnable operation) {
        assertSame(state, app.catalog.get(id).state());
        var beforeRecords = app.records.records();
        var beforePublished = List.copyOf(app.published);
        var beforeAudit = app.audit.events();
        var beforeMail = email.sent();

        var error = assertThrows(IllegalStateException.class, operation::run);

        assertTrue(error.getMessage().contains(reason));
        assertSame(state, app.catalog.get(id).state());
        assertEquals(beforeRecords, app.records.records());
        assertEquals(beforePublished, app.published);
        assertEquals(beforeAudit, app.audit.events());
        assertEquals(beforeMail, email.sent());
    }

    @Test
    void l05ReturnAndReborrowSwitchesPolicyOnEveryRequest() {
        var expected = new ArrayList<BorrowRecord>();
        for (int i = 0; i < 6; i++) {
            boolean isStudent = i % 2 == 0;
            var request = isStudent ? student : new BorrowRequest("T2", TEACHER, "B1");
            var record = new BorrowRecord(request.borrowerId(), "B1", isStudent ? 14 : 30);
            expected.add(record);

            assertEquals(record, app.service.borrow(request));
            assertSame(BORROWED, app.catalog.get("B1").state());
            assertEquals(expected, app.records.records());
            assertEquals(expected.size(), app.published.size());
            assertEquals(new BorrowSucceededEvent(record), app.published.getLast());
            assertEquals(app.published, app.audit.events());
            assertEquals(expected.size(), email.sent().size());

            app.service.returnBook("B1");
            assertSame(AVAILABLE, app.catalog.get("B1").state());
            assertEquals(expected, app.records.records());
            assertEquals(expected.size(), app.published.size());
            assertEquals(app.published, app.audit.events());
            assertEquals(expected.size(), email.sent().size());
        }
    }

    @Test
    void routerSelectsTheInjectedStrategy() {
        var studentPolicy = new StudentPolicy();
        var teacherPolicy = new TeacherPolicy();
        var router = new BorrowPolicyRouter(studentPolicy, teacherPolicy);
        assertSame(studentPolicy, router.select(STUDENT));
        assertSame(teacherPolicy, router.select(TEACHER));
        assertSame(studentPolicy, router.select(STUDENT));
    }

    @Test
    void templateUsesExtensionOnlyAfterStateCheck() {
        List<BorrowRequest> calculations = new ArrayList<>();
        // 用不同的测试借期验证模板确实采用扩展点的返回值。
        var workflow = new AbstractBorrowWorkflow(app.records, app.publisher) {
            @Override
            protected int calculateDays(BorrowRequest request) {
                assertSame(AVAILABLE, app.catalog.get(request.bookId()).state());
                assertTrue(app.records.records().isEmpty());
                calculations.add(request);
                return 21;
            }
        };
        LibraryOperations service = new LibraryService(app.catalog, workflow);
        var expected = new BorrowRecord("S1", "B1", 21);
        assertEquals(expected, service.borrow(student));
        assertEquals(List.of(expected), app.records.records());
        assertEquals(List.of(new BorrowSucceededEvent(expected)), app.published);
        assertRejected("B1", BORROWED, "BORROWED", () -> service.borrow(student));
        assertEquals(List.of(student), calculations);
    }
}
