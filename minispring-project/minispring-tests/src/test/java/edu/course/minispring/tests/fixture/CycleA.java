package edu.course.minispring.tests.fixture;

/**
 * 循环依赖的一端：构造器需要 {@link CycleB}（T07）。
 */
public class CycleA {

    private final CycleB b;

    public CycleA(CycleB b) {
        this.b = b;
    }

    public CycleB b() {
        return b;
    }
}
