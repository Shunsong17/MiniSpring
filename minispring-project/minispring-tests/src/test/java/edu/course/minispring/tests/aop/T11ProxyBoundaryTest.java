package edu.course.minispring.tests.aop;
import edu.course.minispring.aop.ProxyFactory;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static edu.course.minispring.tests.aop.AopFixtures.*;
/** Proxy boundary tests. Actual container injection is an A/B integration acceptance item. */
class T11ProxyBoundaryTest {
    @Test void constructorReceivesInterfaceProxyAndCallsAreEnhanced() {
        var trace = new ArrayList<String>(); var factory = new ProxyFactory(trace::add);
        var proxy = factory.requireType(factory.createProxy(new Service(trace)), Operations.class);
        assertEquals("ok:injected", new Client(proxy).execute()); assertEquals(5, trace.size());
    }
    @Test void concreteTypeRequestHasActionableError() {
        var factory = new ProxyFactory(); var proxy = factory.createProxy(new Service(new ArrayList<>()));
        var error = assertThrows(IllegalArgumentException.class, () -> factory.requireType(proxy, Service.class));
        assertTrue(error.getMessage().contains("interface")); assertTrue(error.getMessage().contains(Service.class.getName()));
    }
    @Test void monitoredClassWithoutInterfacesFailsClearly() {
        var error = assertThrows(IllegalArgumentException.class, () -> new ProxyFactory().createProxy(new NoInterface()));
        assertTrue(error.getMessage().contains("interface")); assertTrue(error.getMessage().contains(NoInterface.class.getName()));
    }
    @Test void interfaceRequestKeepsSameProxy() {
        var factory = new ProxyFactory(); var proxy = factory.createProxy(new Service(new ArrayList<>()));
        assertSame(proxy, factory.requireType(proxy, Operations.class));
    }
}

