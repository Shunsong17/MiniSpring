package edu.whu.minispring.demo.venue;

import java.util.ArrayList;
import java.util.List;

/** 两个模拟渠道分别持有发送记录，按调用顺序保存。 */
public abstract class RecordingNoticeSender implements NoticeSender {
    public record Notice(String recipient, String message) {}

    private final List<Notice> sent = new ArrayList<>();

    @Override
    public void send(String recipient, String message) {
        sent.add(new Notice(recipient, message));
    }

    public List<Notice> sent() {
        return List.copyOf(sent);
    }
}

