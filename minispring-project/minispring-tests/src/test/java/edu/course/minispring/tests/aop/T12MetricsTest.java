package edu.course.minispring.tests.aop;
import edu.course.minispring.factory.BeanFactory;
import edu.course.minispring.metrics.BeanAccessStats;
import edu.course.minispring.metrics.MetricsBeanFactory;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class T12MetricsTest {
    static final class Factory implements BeanFactory {
        final Object bean = new Object(); final IllegalArgumentException failure = new IllegalArgumentException("missing");
        public Object getBean(String name) { if (!"bean".equals(name)) throw failure; return bean; }
        public <T> T getBean(Class<T> type) { if (type != Object.class) throw failure; return type.cast(bean); }
    }
    @Test void twoSuccessesOneFailureAndOriginalException() {
        var delegate = new Factory(); var metrics = new MetricsBeanFactory(delegate);
        assertSame(delegate.bean, metrics.getBean("bean")); assertSame(delegate.bean, metrics.getBean(Object.class));
        assertSame(delegate.failure, assertThrows(IllegalArgumentException.class, () -> metrics.getBean("missing")));
        assertEquals(new BeanAccessStats(3, 2, 1), metrics.getBeanAccessStats());
    }
    @Test void typeFailureIsCountedExactlyOnce() {
        var delegate = new Factory(); var metrics = new MetricsBeanFactory(delegate);
        assertSame(delegate.failure, assertThrows(IllegalArgumentException.class, () -> metrics.getBean(String.class)));
        assertEquals(new BeanAccessStats(1, 0, 1), metrics.getBeanAccessStats());
    }
    @Test void snapshotIsImmutableAndReadingDoesNotCount() {
        var metrics = new MetricsBeanFactory(new Factory()); var before = metrics.getBeanAccessStats();
        metrics.getBean("bean"); assertEquals(new BeanAccessStats(0, 0, 0), before);
        assertTrue(BeanAccessStats.class.isRecord()); assertEquals(new BeanAccessStats(1, 1, 0), metrics.getBeanAccessStats());
        assertEquals(metrics.getBeanAccessStats(), metrics.getBeanAccessStats());
    }
    @Test void errorStillMaintainsCounterInvariant() {
        var failure = new AssertionError("factory failure");
        var metrics = new MetricsBeanFactory(new BeanFactory() {
            public Object getBean(String name) { throw failure; }
            public <T> T getBean(Class<T> type) { throw failure; }
        });
        assertSame(failure, assertThrows(AssertionError.class, () -> metrics.getBean("bad")));
        assertEquals(new BeanAccessStats(1, 0, 1), metrics.getBeanAccessStats());
    }
    @Test void nullDelegateIsRejected() { assertThrows(NullPointerException.class, () -> new MetricsBeanFactory(null)); }
}

