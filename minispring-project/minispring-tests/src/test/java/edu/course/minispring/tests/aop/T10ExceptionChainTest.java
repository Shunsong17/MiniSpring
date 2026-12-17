package edu.course.minispring.tests.aop;
import edu.course.minispring.aop.ProxyFactory;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static edu.course.minispring.tests.aop.AopFixtures.*;
class T10ExceptionChainTest {
    @Test void sameRuntimeExceptionEscapesAndBothFinallyBlocksExecute() {
        var trace = new ArrayList<String>(); var target = new Service(trace);
        var proxy = (Operations) new ProxyFactory(trace::add).createProxy(target);
        assertSame(target.failure, assertThrows(IllegalStateException.class, proxy::fail));
        assertEquals(List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"), trace); assertEquals(1, target.calls);
    }
    @Test void nextCallStillWorksAfterFailure() {
        var trace = new ArrayList<String>(); var target = new Service(trace);
        var proxy = (Operations) new ProxyFactory(trace::add).createProxy(target);
        assertThrows(IllegalStateException.class, proxy::fail); trace.clear();
        assertEquals("ok:recover", proxy.work("recover")); assertEquals(5, trace.size()); assertEquals(2, target.calls);
    }
    @Test void errorsAreAlsoUnwrappedAndFinallyRuns() {
        var trace = new ArrayList<String>(); var target = new ErrorService();
        var proxy = (ErrorOperations) new ProxyFactory(trace::add).createProxy(target);
        assertSame(target.failure, assertThrows(AssertionError.class, proxy::crash));
        assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), trace);
    }
}

