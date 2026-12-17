package edu.whu.minispring.demo.library;

import edu.course.minispring.annotation.*;
import edu.course.minispring.aop.ProxyFactory;
import edu.whu.minispring.demo.venue.VenueOperations;
import edu.whu.minispring.demo.venue.VenueService;
import edu.whu.minispring.demo.venue.VenueStore;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Compatibility with C's real business code, manually assembled until A delivers the container. */
class BusinessAopCompatibilityTest {
    @Test void venueReceiptAndNotificationSurviveAop() {
        var trace = new ArrayList<String>();
        var sender = new edu.whu.minispring.demo.venue.EmailNoticeSender();
        var target = new VenueService(new VenueStore(), sender);
        var service = (VenueOperations) new ProxyFactory(trace::add).createProxy(target);
        assertTrue(Proxy.isProxyClass(service.getClass()));
        assertEquals("场地已登记:A-801:教学楼201", service.reserve("A-801", "教学楼201", "小林"));
        assertEquals(1, service.getRegisteredCount()); assertEquals(1, sender.sent().size());
        assertEquals("小林", sender.sent().getFirst().recipient());
        assertEquals("场地已登记:A-801:教学楼201", sender.sent().getFirst().message());
        assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), trace);
    }
    @Test void venueQualifierIsPublishedForContainerIntegration() {
        var parameter = VenueService.class.getConstructors()[0].getParameters()[1];
        assertNotNull(parameter.getAnnotation(Qualifier.class));
        assertEquals("emailNotice", parameter.getAnnotation(Qualifier.class).value());
    }
    @Test void libraryWorkflowAndObserversSurviveAopWithExactTrace() {
        var trace = new ArrayList<String>(); var sender = new EmailNoticeSender(); var fixture = new LibraryFixture(sender);
        fixture.publisher.addListener(event -> trace.add("target"));
        var service = (LibraryOperations) new ProxyFactory(trace::add).createProxy(fixture.service);
        assertTrue(Proxy.isProxyClass(service.getClass()));
        assertEquals(14, service.borrow(new BorrowRequest("student", BorrowRequest.Role.STUDENT, "B1")).days());
        assertEquals(1, fixture.records.records().size()); assertEquals(1, sender.sent().size()); assertEquals(1, fixture.published.size());
        assertEquals(List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"), trace);
    }
    @Test void rejectedBorrowStillExitsBothInterceptorsAndAddsNoRecord() {
        var trace = new ArrayList<String>(); var fixture = new LibraryFixture(new EmailNoticeSender());
        var service = (LibraryOperations) new ProxyFactory(trace::add).createProxy(fixture.service);
        assertThrows(IllegalStateException.class, () -> service.borrow(new BorrowRequest("student", BorrowRequest.Role.STUDENT, "B3")));
        assertEquals(0, fixture.records.records().size()); assertTrue(fixture.published.isEmpty());
        assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), trace);
    }
}

