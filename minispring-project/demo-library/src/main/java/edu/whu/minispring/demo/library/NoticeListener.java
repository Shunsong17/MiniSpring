package edu.whu.minispring.demo.library;

import java.util.function.Consumer;

public final class NoticeListener implements Consumer<BorrowSucceededEvent> {
    private final NoticeSender sender;

    public NoticeListener(NoticeSender sender) {
        this.sender = sender;
    }

    @Override
    public void accept(BorrowSucceededEvent event) {
        BorrowRecord record = event.record();
        String message = "借阅成功:" + record.bookId() + ":借期" + record.days() + "天";
        sender.send(record.borrowerId(), message);
    }
}

