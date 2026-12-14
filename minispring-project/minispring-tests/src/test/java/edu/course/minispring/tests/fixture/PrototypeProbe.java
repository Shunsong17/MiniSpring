package edu.course.minispring.tests.fixture;

import edu.course.minispring.annotation.Destroy;
import edu.course.minispring.annotation.Init;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 原型观测替身：每次请求都应新建并重新初始化，且容器不负责销毁（T03）。
 */
public class PrototypeProbe {

    public static final AtomicInteger CONSTRUCTIONS = new AtomicInteger();
    public static final AtomicInteger INITS = new AtomicInteger();
    public static final AtomicInteger DESTROYS = new AtomicInteger();

    private final int sequence;

    public PrototypeProbe() {
        this.sequence = CONSTRUCTIONS.incrementAndGet();
    }

    @Init
    public void init() {
        INITS.incrementAndGet();
    }

    @Destroy
    public void destroy() {
        DESTROYS.incrementAndGet();
    }

    public int sequence() {
        return sequence;
    }

    public static void reset() {
        CONSTRUCTIONS.set(0);
        INITS.set(0);
        DESTROYS.set(0);
    }
}
