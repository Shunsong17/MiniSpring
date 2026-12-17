package edu.course.minispring.tests.aop;
import edu.course.minispring.annotation.Monitored;
import java.util.List;

final class AopFixtures {
    public interface Operations {
        String work(String value);
        void fail();
        int count();
        String outer();
        @Monitored String interfaceOnly();
    }
    public static class Service implements Operations {
        final List<String> trace;
        int calls;
        final IllegalStateException failure = new IllegalStateException("business failure");
        public Service(List<String> trace) { this.trace = trace; }
        @Monitored public String work(String value) { calls++; trace.add("target"); return "ok:" + value; }
        @Monitored public void fail() { calls++; trace.add("target"); throw failure; }
        public int count() { return calls; }
        public String outer() { return work("self"); }
        public String interfaceOnly() { return "plain"; }
    }
    public static class NoInterface { @Monitored public void run() {} }
    public static class Plain { public void run() {} }
    public interface Parent { String inherited(); }
    public static class ParentService implements Parent { @Monitored public String inherited() { return "inherited"; } }
    public static class ChildService extends ParentService {}
    public interface HiddenContract { String visible(); }
    public static class HiddenMonitor implements HiddenContract {
        public String visible() { return "visible"; }
        @Monitored private void hidden() {}
    }
    public interface ObjectContract { String toString(); }
    public static class ObjectService implements ObjectContract { @Monitored public String toString() { return "object"; } }
    public interface ErrorOperations { void crash(); }
    public static class ErrorService implements ErrorOperations {
        final AssertionError failure = new AssertionError("fatal");
        @Monitored public void crash() { throw failure; }
    }
    public record Client(Operations dependency) { public String execute() { return dependency.work("injected"); } }
}

