package edu.whu.minispring.demo.library;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;

/**
 * 图书借阅演示入口：验证任务书 6.2 的借阅、归还、拒借、事件与渠道切换。
 *
 * <pre>
 *   java -cp "minispring-core/target/classes;demo-library/target/classes" \
 *        edu.whu.minispring.demo.library.LibraryDemoMain [email|sms]
 * </pre>
 *
 * 不传参数或传 email 使用模拟邮件；传 sms 时只把注册的通知实现换成
 * {@link LegacySmsClient} + {@link SmsNoticeAdapter}，借阅主流程与监听器完全相同。
 */
public final class LibraryDemoMain {

    private LibraryDemoMain() {
    }

    public static void main(String[] args) {
        String channel = args.length > 0 ? args[0] : "email";
        boolean sms = "sms".equalsIgnoreCase(channel);
        System.out.println("MiniSpring 图书借阅演示（通知渠道: " + (sms ? "短信适配器" : "模拟邮件") + "）");
        System.out.println("============================================================");

        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            registerCommon(ctx);
            if (sms) {
                ctx.register("legacySmsClient", LegacySmsClient.class, ScopeType.SINGLETON);
                ctx.register("smsNoticeAdapter", SmsNoticeAdapter.class, ScopeType.SINGLETON);
            } else {
                ctx.register("noticeSender", EmailNoticeSender.class, ScopeType.SINGLETON);
            }
            ctx.register("noticeListener", NoticeListener.class, ScopeType.SINGLETON);
            ctx.register("auditListener", AuditListener.class, ScopeType.SINGLETON);
            ctx.start();

            LibraryOperations operations = ctx.getBean(LibraryOperations.class);
            BookCatalog catalog = ctx.getBean(BookCatalog.class);
            BorrowRecordStore records = ctx.getBean(BorrowRecordStore.class);
            BorrowEventPublisher publisher = ctx.getBean(BorrowEventPublisher.class);
            AuditListener audit = ctx.getBean(AuditListener.class);
            NoticeListener notice = ctx.getBean(NoticeListener.class);

            System.out.println("1) 对外对象类型: " + operations.getClass().getTypeName()
                    + "（LibraryService.borrow 标注 @Monitored）");
            catalog.add(new Book("B1", BookState.AVAILABLE));
            catalog.add(new Book("B2", BookState.AVAILABLE));
            catalog.add(new Book("B3", BookState.MAINTENANCE));
            publisher.addListener(audit);
            publisher.addListener(notice);

            BorrowRecord student = operations.borrow(
                    new BorrowRequest("s-1", BorrowRequest.Role.STUDENT, "B1"));
            System.out.println("2) 学生借阅 B1: " + student + "，状态=" + stateName(catalog.get("B1").state()));

            operations.returnBook("B1");
            System.out.println("3) 归还 B1 后状态: " + stateName(catalog.get("B1").state()));
            BorrowRecord teacher = operations.borrow(
                    new BorrowRequest("t-1", BorrowRequest.Role.TEACHER, "B1"));
            System.out.println("4) 教师借阅 B1: " + teacher + "（策略随身份切换）");
            System.out.println("   借阅记录: " + records.records());
            System.out.println("   审计事件数: " + audit.events().size());

            try {
                operations.borrow(new BorrowRequest("x-1", BorrowRequest.Role.STUDENT, "B3"));
            } catch (RuntimeException e) {
                System.out.println("5) 维修中图书拒借: " + e.getMessage());
            }
            System.out.println("   拒借后记录数: " + records.records().size()
                    + "，审计事件数: " + audit.events().size() + "（均未增加）");

            if (sms) {
                LegacySmsClient smsClient = ctx.getBean(LegacySmsClient.class);
                System.out.println("6) 短信网关调用: " + smsClient.calls());
            } else {
                EmailNoticeSender email = ctx.getBean(EmailNoticeSender.class);
                System.out.println("6) 邮件通知: " + email.sent());
            }
            System.out.println("7) 统计快照: " + ctx.getBeanAccessStats().describe());
        }
    }

    private static String stateName(BookState state) {
        if (state == BookState.AVAILABLE) {
            return "AVAILABLE";
        }
        if (state == BookState.BORROWED) {
            return "BORROWED";
        }
        if (state == BookState.MAINTENANCE) {
            return "MAINTENANCE";
        }
        return String.valueOf(state);
    }

    private static void registerCommon(MiniApplicationContext ctx) {
        ctx.register("bookCatalog", BookCatalog.class, ScopeType.SINGLETON);
        ctx.register("recordStore", BorrowRecordStore.class, ScopeType.SINGLETON);
        ctx.register("eventPublisher", BorrowEventPublisher.class, ScopeType.SINGLETON);
        ctx.register("studentPolicy", StudentPolicy.class, ScopeType.SINGLETON);
        ctx.register("teacherPolicy", TeacherPolicy.class, ScopeType.SINGLETON);
        ctx.register("policyRouter", BorrowPolicyRouter.class, ScopeType.SINGLETON);
        ctx.register("workflow", CampusBorrowWorkflow.class, ScopeType.SINGLETON);
        ctx.register("libraryService", LibraryService.class, ScopeType.SINGLETON);
    }
}
