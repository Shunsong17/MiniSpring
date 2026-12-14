package edu.course.minispring.metrics;

/**
 * Bean 访问统计的只读快照（任务书 4.5）。
 *
 * <p>不可变记录：调用方拿到的是一份拷贝，无法反向影响计数器。
 * 不变式 {@code total = successful + failed} 在构造时校验，保证任何时刻读到的快照都自洽。</p>
 *
 * @param totalRequests      对外 getBean 请求总数
 * @param successfulRequests 成功次数
 * @param failedRequests     失败次数
 */
public record BeanAccessStats(long totalRequests, long successfulRequests, long failedRequests) {

    public BeanAccessStats {
        if (totalRequests < 0 || successfulRequests < 0 || failedRequests < 0) {
            throw new IllegalArgumentException("统计值不能为负数");
        }
        if (totalRequests != successfulRequests + failedRequests) {
            throw new IllegalArgumentException("统计不自洽：total(" + totalRequests + ") 应等于 successful("
                    + successfulRequests + ") + failed(" + failedRequests + ")");
        }
    }

    /** 未装配统计装饰器时的零值快照。 */
    public static BeanAccessStats empty() {
        return new BeanAccessStats(0, 0, 0);
    }

    public String describe() {
        return "totalRequests=" + totalRequests
                + ", successfulRequests=" + successfulRequests
                + ", failedRequests=" + failedRequests;
    }
}
