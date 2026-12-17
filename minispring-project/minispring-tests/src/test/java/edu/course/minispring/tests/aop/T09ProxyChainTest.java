package edu.course.minispring.tests.aop;
import edu.course.minispring.aop.ProxyFactory;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static edu.course.minispring.tests.aop.AopFixtures.*;

class T09ProxyChainTest {
    @Test void monitoredMethodHasFixedOrderAndOneTargetCall() {
        var trace = new ArrayList<String>(); var target = new Service(trace);
        var proxy = (Operations) new ProxyFactory(trace::add).createProxy(target);
        assertTrue(Proxy.isProxyClass(proxy.getClass()));
        assertEquals("ok:input", proxy.work("input"));
        assertEquals(List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"), trace);
        assertEquals(1, target.calls);
    }
    @Test void everyInvocationHasFreshChainAndPreservesReturnValue() {
        var trace = new ArrayList<String>(); var target = new Service(trace);
        var proxy = (Operations) new ProxyFactory(trace::add).createProxy(target);
        assertEquals("ok:a", proxy.work("a")); assertEquals("ok:b", proxy.work("b"));
        assertEquals(2, target.calls); assertEquals(10, trace.size());
    }
    @Test void unannotatedMethodAndInterfaceOnlyAnnotationAreNotIntercepted() {
        var trace = new ArrayList<String>(); var proxy = (Operations) new ProxyFactory(trace::add).createProxy(new Service(trace));
        assertEquals(0, proxy.count()); assertEquals("plain", proxy.interfaceOnly()); assertTrue(trace.isEmpty());
    }
    @Test void selfInvocationBypassesProxy() {
        var trace = new ArrayList<String>(); var proxy = (Operations) new ProxyFactory(trace::add).createProxy(new Service(trace));
        assertEquals("ok:self", proxy.outer()); assertEquals(List.of("target"), trace);
    }
    @Test void inheritedInterfacesAndPublicImplementationMethodsAreRecognized() {
        var trace = new ArrayList<String>(); var proxy = new ProxyFactory(trace::add).createProxy(new ChildService());
        assertTrue(Proxy.isProxyClass(proxy.getClass())); assertEquals("inherited", ((Parent) proxy).inherited()); assertEquals(4, trace.size());
    }
    @Test void unmonitoredClassKeepsOriginalReference() {
        var target = new Plain(); assertSame(target, new ProxyFactory().createProxy(target));
    }
    @Test void privateMonitoredMethodIsIgnored() {
        var target = new HiddenMonitor(); assertSame(target, new ProxyFactory().createProxy(target));
    }
    @Test void objectMethodsUseIdentityAndDoNotEnterInterceptors() {
        var trace = new ArrayList<String>(); var proxy = new ProxyFactory(trace::add).createProxy(new Service(trace));
        assertTrue(proxy.equals(proxy)); assertFalse(proxy.equals(new Object()));
        assertEquals(System.identityHashCode(proxy), proxy.hashCode()); assertNotNull(proxy.toString()); assertTrue(trace.isEmpty());
    }
    @Test void objectMethodsAreExcludedEvenWhenRedeclaredAndAnnotated() {
        var trace = new ArrayList<String>(); var target = new ObjectService();
        assertSame(target, new ProxyFactory(trace::add).createProxy(target)); assertTrue(trace.isEmpty());
    }
}

