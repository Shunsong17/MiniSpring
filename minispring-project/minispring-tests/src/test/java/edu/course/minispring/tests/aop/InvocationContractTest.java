package edu.course.minispring.tests.aop;
import edu.course.minispring.aop.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;
import static edu.course.minispring.tests.aop.AopFixtures.*;
class InvocationContractTest {
    @Test void responsibilityChainIsExtensibleAndTargetCannotBeRunTwice() throws Throwable {
        var trace = new ArrayList<String>(); var target = new Service(trace);
        MethodInterceptor first = invocation -> { trace.add("first-enter"); try { return invocation.proceed(); } finally { trace.add("first-exit"); } };
        MethodInterceptor second = invocation -> { trace.add("second"); return invocation.proceed(); };
        var call = new MethodInvocation(target, Service.class.getMethod("work", String.class), new Object[]{"chain"}, List.of(first, second));
        assertEquals("ok:chain", call.proceed()); assertEquals(List.of("first-enter", "second", "target", "first-exit"), trace);
        assertThrows(IllegalStateException.class, call::proceed); assertEquals(1, target.calls);
    }
    @Test void timerReportsActualNonNegativeNanosecondsOnFailure() throws Throwable {
        var trace = new ArrayList<String>(); var duration = new AtomicLong(-1); var target = new Service(trace);
        var timer = new TimerInterceptor(trace::add, duration::set);
        var call = new MethodInvocation(target, Service.class.getMethod("fail"), null, List.of(timer));
        assertSame(target.failure, assertThrows(IllegalStateException.class, call::proceed));
        assertTrue(duration.get() >= 0); assertEquals(List.of("timer-start", "target", "timer-end"), trace);
    }
    @Test void targetCannotBeRetriedAfterItThrows() throws Throwable {
        var target = new Service(new ArrayList<>());
        var call = new MethodInvocation(target, Service.class.getMethod("fail"), null, List.of());
        assertSame(target.failure, assertThrows(IllegalStateException.class, call::proceed));
        assertThrows(IllegalStateException.class, call::proceed); assertEquals(1, target.calls);
    }
}

