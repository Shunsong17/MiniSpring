package edu.whu.minispring.demo.library;

import java.util.ArrayList;
import java.util.List;

/** 独立测试的手动装配入口。邮件和短信共用整个借阅流程，只替换 sender。 */
final class LibraryFixture {
    final BookCatalog catalog = new BookCatalog();
    final BorrowRecordStore records = new BorrowRecordStore();
    final BorrowEventPublisher publisher = new BorrowEventPublisher();
    final AuditListener audit = new AuditListener();
    final List<BorrowSucceededEvent> published = new ArrayList<>();
    final NoticeListener notice;
    final LibraryOperations service;

    LibraryFixture(NoticeSender sender) {
        catalog.add(new Book("B1", BookState.AVAILABLE));
        catalog.add(new Book("B2", BookState.AVAILABLE));
        catalog.add(new Book("B3", BookState.MAINTENANCE));

        notice = new NoticeListener(sender);
        publisher.addListener(notice);
        publisher.addListener(audit);
        // 独立订阅成功事件，避免仅由通知或审计次数反推发布次数。
        publisher.addListener(published::add);

        var router = new BorrowPolicyRouter(new StudentPolicy(), new TeacherPolicy());
        var workflow = new CampusBorrowWorkflow(records, publisher, router);
        service = new LibraryService(catalog, workflow);
    }
}
