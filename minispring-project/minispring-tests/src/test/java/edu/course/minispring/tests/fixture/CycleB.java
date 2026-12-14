package edu.course.minispring.tests.fixture;

/**
 * 循环依赖的另一端：构造器需要 {@link CycleA}（T07）。
 */
public class CycleB {

    private final CycleA a;

    public CycleB(CycleA a) {
        this.a = a;
    }

    public CycleA a() {
        return a;
    }
}
