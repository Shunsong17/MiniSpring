package edu.course.minispring.tests.fixture;

import edu.course.minispring.annotation.Destroy;
import edu.course.minispring.annotation.Init;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 单例观测替身：记录构造、初始化、销毁次数（T02、T08）。
 */
public class SingletonProbe {

    public static final AtomicInteger CONSTRUCTIONS = new AtomicInteger();
    public static final AtomicInteger INITS = new AtomicInteger();
    public static final AtomicInteger DESTROYS = new AtomicInteger();

    public SingletonProbe() {
        CONSTRUCTIONS.incrementAndGet();
    }

    @Init
    public void init() {
        INITS.incrementAndGet();
    }

    @Destroy
    public void destroy() {
        DESTROYS.incrementAndGet();
    }

    public static void reset() {
        CONSTRUCTIONS.set(0);
        INITS.set(0);
        DESTROYS.set(0);
    }
}
