package edu.course.minispring.beans;

/**
 * 容器生命周期状态：NEW → RUNNING → CLOSED。
 *
 * <p>任务书 4.1 把“何时可以注册”和“何时可以获取”绑定到状态上：
 * 只有 NEW 允许 register，只有 RUNNING 允许对外 getBean，CLOSED 之后一律拒绝。
 * 用显式状态而不是若干布尔标志，是为了让非法调用有唯一的判断点。</p>
 */
public enum ContainerState {

    /** 可注册定义，尚不可获取 Bean。 */
    NEW("新建"),

    /** 已启动，可获取 Bean；不再接受注册。 */
    RUNNING("运行中"),

    /** 已关闭，拒绝任何注册与获取。 */
    CLOSED("已关闭");

    private final String description;

    ContainerState(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
