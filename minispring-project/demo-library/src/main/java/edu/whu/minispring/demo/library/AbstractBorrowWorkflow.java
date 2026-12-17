package edu.whu.minispring.demo.library;

public abstract class AbstractBorrowWorkflow {
    private final BorrowRecordStore records;
    private final BorrowEventPublisher publisher;

    protected AbstractBorrowWorkflow(BorrowRecordStore records, BorrowEventPublisher publisher) {
        this.records = records;
        this.publisher = publisher;
    }

    /** 借期规则可替换，状态检查、保存与同步发布的顺序固定。 */
    final BorrowRecord execute(Book book, BorrowRequest request) {
        int days = book.borrow(() -> calculateDays(request));
        BorrowRecord record = new BorrowRecord(request.borrowerId(), book.id(), days);
        records.save(record);
        publisher.publish(new BorrowSucceededEvent(record));
        return record;
    }

    protected abstract int calculateDays(BorrowRequest request);
}

