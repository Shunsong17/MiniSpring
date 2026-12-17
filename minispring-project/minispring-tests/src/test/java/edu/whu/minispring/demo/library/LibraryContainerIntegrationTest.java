package edu.whu.minispring.demo.library;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;
import edu.course.minispring.aop.JdkProxyBeanEnhancer;
import edu.course.minispring.metrics.BeanAccessStats;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T18 的真实容器验收：用 {@link MiniApplicationContext} 装配图书借阅业务。
 *
 * <p>两套配置只在“注册哪个通知实现”上不同：一套注册模拟邮件发送器，另一套注册
 * {@link LegacySmsClient} + {@link SmsNoticeAdapter}。借阅工作流、策略、状态、事件发布器与
 * {@link NoticeListener} 的主体逻辑都不需要修改，验证“渠道切换被限制在装配与适配层”。</p>
 */
@DisplayName("T18 真实容器装配图书借阅：接口代理、事件观察者与短信适配")
class LibraryContainerIntegrationTest {

    /** 两套配置共有的业务组件（不含通知发送器与监听器）。 */
    private static void registerCommonComponents(MiniApplicationContext ctx) {
        ctx.register("bookCatalog", BookCatalog.class, ScopeType.SINGLETON);
        ctx.register("recordStore", BorrowRecordStore.class, ScopeType.SINGLETON);
        ctx.register("eventPublisher", BorrowEventPublisher.class, ScopeType.SINGLETON);
        ctx.register("studentPolicy", StudentPolicy.class, ScopeType.SINGLETON);
        ctx.register("teacherPolicy", TeacherPolicy.class, ScopeType.SINGLETON);
        ctx.register("policyRouter", BorrowPolicyRouter.class, ScopeType.SINGLETON);
        ctx.register("workflow", CampusBorrowWorkflow.class, ScopeType.SINGLETON);
        ctx.register("libraryService", LibraryService.class, ScopeType.SINGLETON);
    }

    @Test
    @DisplayName("T18 邮件渠道：借阅成功事件先存记录再通知，归还后可再借，拒借不改状态")
    void t18_emailChannelThroughRealContainer() {
        List<String> trace = new ArrayList<>();
        try (MiniApplicationContext ctx = new MiniApplicationContext(new JdkProxyBeanEnhancer(trace::add))) {
            registerCommonComponents(ctx);
            ctx.register("noticeSender", EmailNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("noticeListener", NoticeListener.class, ScopeType.SINGLETON);
            ctx.register("auditListener", AuditListener.class, ScopeType.SINGLETON);
            ctx.start();

            LibraryOperations operations = ctx.getBean(LibraryOperations.class);
            BookCatalog catalog = ctx.getBean(BookCatalog.class);
            BorrowRecordStore records = ctx.getBean(BorrowRecordStore.class);
            BorrowEventPublisher publisher = ctx.getBean(BorrowEventPublisher.class);
            AuditListener audit = ctx.getBean(AuditListener.class);
            NoticeListener notice = ctx.getBean(NoticeListener.class);
            EmailNoticeSender email = ctx.getBean(EmailNoticeSender.class);

            assertTrue(Proxy.isProxyClass(operations.getClass()), "LibraryService 应被代理");
            catalog.add(new Book("B1", BookState.AVAILABLE));
            catalog.add(new Book("B2", BookState.AVAILABLE));
            catalog.add(new Book("B3", BookState.MAINTENANCE));
            publisher.addListener(audit);
            publisher.addListener(notice);
            List<Integer> recordCountAtEvent = new ArrayList<>();
            publisher.addListener(event -> recordCountAtEvent.add(records.records().size()));

            BeanAccessStats beforeBusinessCalls = ctx.getBeanAccessStats();

            BorrowRecord student = operations.borrow(
                    new BorrowRequest("s-1", BorrowRequest.Role.STUDENT, "B1"));
            assertEquals(14, student.days());
            assertEquals(1, records.records().size());
            assertEquals(List.of(1), recordCountAtEvent, "成功事件应在记录保存之后发布");
            assertEquals(1, audit.events().size());
            assertEquals(1, email.sent().size());
            assertEquals("s-1", email.sent().getFirst().recipient());
            assertEquals("借阅成功:B1:借期14天", email.sent().getFirst().message());
            assertEquals(BookState.BORROWED, catalog.get("B1").state());
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), trace);

            operations.returnBook("B1");
            assertEquals(BookState.AVAILABLE, catalog.get("B1").state());
            BorrowRecord teacher = operations.borrow(
                    new BorrowRequest("t-1", BorrowRequest.Role.TEACHER, "B1"));
            assertEquals(30, teacher.days());
            assertEquals(2, records.records().size());
            assertEquals(2, audit.events().size());
            assertEquals(2, email.sent().size());
            assertEquals(List.of(1, 2), recordCountAtEvent);

            IllegalStateException rejected = assertThrows(IllegalStateException.class,
                    () -> operations.borrow(new BorrowRequest("x-1", BorrowRequest.Role.STUDENT, "B3")));
            assertTrue(rejected.getMessage().contains("MAINTENANCE"), rejected.getMessage());
            assertEquals(2, records.records().size(), "被拒绝的借阅不得新增记录");
            assertEquals(2, email.sent().size(), "被拒绝的借阅不得发送通知");
            assertEquals(2, audit.events().size(), "被拒绝的借阅不得发布成功事件");
            assertEquals(BookState.MAINTENANCE, catalog.get("B3").state());

            assertEquals(12, trace.size(), "三次 borrow 各 4 条拦截器轨迹；returnBook 未标 @Monitored");
            assertEquals(beforeBusinessCalls, ctx.getBeanAccessStats(),
                    "业务方法调用不改变 getBean 统计");
        }
    }

    @Test
    @DisplayName("T18 短信渠道：仅替换注册的通知实现，工作流与监听器主体不变")
    void t18_smsChannelThroughRealContainer() {
        List<String> trace = new ArrayList<>();
        try (MiniApplicationContext ctx = new MiniApplicationContext(new JdkProxyBeanEnhancer(trace::add))) {
            registerCommonComponents(ctx);
            ctx.register("legacySmsClient", LegacySmsClient.class, ScopeType.SINGLETON);
            ctx.register("smsNoticeAdapter", SmsNoticeAdapter.class, ScopeType.SINGLETON);
            ctx.register("noticeListener", NoticeListener.class, ScopeType.SINGLETON);
            ctx.register("auditListener", AuditListener.class, ScopeType.SINGLETON);
            ctx.start();

            LibraryOperations operations = ctx.getBean(LibraryOperations.class);
            BookCatalog catalog = ctx.getBean(BookCatalog.class);
            BorrowEventPublisher publisher = ctx.getBean(BorrowEventPublisher.class);
            AuditListener audit = ctx.getBean(AuditListener.class);
            NoticeListener notice = ctx.getBean(NoticeListener.class);
            LegacySmsClient smsClient = ctx.getBean(LegacySmsClient.class);

            catalog.add(new Book("B1", BookState.AVAILABLE));
            publisher.addListener(audit);
            publisher.addListener(notice);

            BorrowRecord record = operations.borrow(
                    new BorrowRequest("s-1", BorrowRequest.Role.STUDENT, "B1"));

            assertEquals(14, record.days());
            assertEquals(1, smsClient.calls().size(), "短信适配器应把通知转给第三方模拟组件");
            assertEquals("s-1", smsClient.calls().getFirst().phone());
            assertEquals("借阅成功:B1:借期14天", smsClient.calls().getFirst().text());
            assertEquals(1, audit.events().size(), "审计监听器仍应收到同一事件");
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), trace);
        }
    }
}
