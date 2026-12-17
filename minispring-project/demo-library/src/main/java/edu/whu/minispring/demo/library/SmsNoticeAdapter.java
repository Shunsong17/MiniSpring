package edu.whu.minispring.demo.library;

public final class SmsNoticeAdapter implements NoticeSender {
    private final LegacySmsClient client;

    public SmsNoticeAdapter(LegacySmsClient client) {
        this.client = client;
    }

    @Override
    public void send(String recipient, String message) {
        if (!client.pushText(recipient, message)) {
            throw new NoticeFailedException("短信通知失败：网关返回 false");
        }
    }
}

