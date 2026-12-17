package edu.course.minispring.tests.aop;
import edu.course.minispring.aop.ProxyFactory;
import edu.course.minispring.factory.BeanFactory;
import edu.course.minispring.metrics.BeanAccessStats;
import edu.course.minispring.metrics.MetricsBeanFactory;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static edu.course.minispring.tests.aop.AopFixtures.*;
/** Real decorator plus a test-only factory. Does not implement A's container. */
class T13MetricsBoundaryTest {
    static final class RecursiveFactory implements BeanFactory {
        final List<String> trace = new ArrayList<>();
        final Object singleton = new ProxyFactory(trace::add).createProxy(new Service(trace));
        int internalLookups;
        public Object getBean(String name) {
            internalLookups++;
            return switch(name) {
                case "service" -> singleton;
                case "client" -> new Client((Operations) getBean("service"));
                case "prototype" -> new Object();
                default -> throw new IllegalArgumentException("missing");
            };
        }
        public <T> T getBean(Class<T> type) { return type.cast(getBean("service")); }
    }
    @Test void recursiveResolutionOnlyCountsTheExternalRequest() {
        var delegate = new RecursiveFactory(); var metrics = new MetricsBeanFactory(delegate);
        var client = (Client) metrics.getBean("client"); assertEquals(2, delegate.internalLookups);
        assertEquals("ok:injected", client.execute()); assertEquals(5, delegate.trace.size());
        assertEquals(new BeanAccessStats(1, 1, 0), metrics.getBeanAccessStats());
    }
    @Test void decoratorPreservesSingletonAndPrototypeIdentity() {
        var metrics = new MetricsBeanFactory(new RecursiveFactory());
        assertSame(metrics.getBean("service"), metrics.getBean(Operations.class));
        assertNotSame(metrics.getBean("prototype"), metrics.getBean("prototype"));
        assertEquals(new BeanAccessStats(4, 4, 0), metrics.getBeanAccessStats());
    }
    @Test void businessCallsDoNotIncreaseRetrievalCounters() {
        var metrics = new MetricsBeanFactory(new RecursiveFactory()); var service = metrics.getBean(Operations.class);
        service.work("one"); assertThrows(IllegalStateException.class, service::fail);
        assertEquals(new BeanAccessStats(1, 1, 0), metrics.getBeanAccessStats());
    }
}

