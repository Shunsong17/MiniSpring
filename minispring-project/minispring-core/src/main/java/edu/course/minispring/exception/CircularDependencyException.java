package edu.course.minispring.exception;

/**
 * 检测到构造器循环依赖时抛出（任务书 4.2、T07）。
 *
 * <p>消息中携带完整创建路径（A -&gt; B -&gt; A）。框架只检测、不自动解决：
 * 用“提前暴露未初始化对象”之类的手段掩盖循环，会让对象在初始化完成前被他人使用。</p>
 */
public class CircularDependencyException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    private final String path;

    public CircularDependencyException(String path) {
        super("检测到构造器循环依赖：" + path + "。框架只检测、不自动解决：构造器注入无法在不创建"
                + "半成品对象的前提下打破该环，请调整依赖方向、抽取第三方协作对象，"
                + "或改用不构成环的设计。");
        this.path = path;
    }

    /** 返回形如 {@code cycleA -> cycleB -> cycleA} 的创建路径。 */
    public String path() {
        return path;
    }
}
