package edu.whu.minispring.demo.library;

import org.junit.jupiter.api.Test;

import java.util.List;

import static edu.whu.minispring.demo.library.BorrowRequest.Role.STUDENT;
import static org.junit.jupiter.api.Assertions.*;

class SmsNoticeAdapterTest {
    @Test
    void forwardsRecipientAndMessageExactlyOnce() {
        var client = new LegacySmsClient();
        NoticeSender sender = new SmsNoticeAdapter(client);

        sender.send("13800000001", "图书 B-7 已借出");

        assertEquals(List.of(new LegacySmsClient.Call("13800000001", "图书 B-7 已借出")),
                client.calls());
    }

    @Test
    void l08MapsFalseToNoticeFailureWithoutRetry() {
        var client = new LegacySmsClient(false);
        NoticeSender sender = new SmsNoticeAdapter(client);

        var error = assertThrows(NoticeFailedException.class,
                () -> sender.send("13800000002", "发送测试"));

        assertTrue(error.getMessage().contains("短信通知失败"));
        assertEquals(List.of(new LegacySmsClient.Call("13800000002", "发送测试")), client.calls());
    }

    @Test
    void l07SwitchesChannelByAssemblyOnly() {
        var email = new EmailNoticeSender();
        var client = new LegacySmsClient();
        var mailApp = new LibraryFixture(email);
        var smsApp = new LibraryFixture(new SmsNoticeAdapter(client));
        var request = new BorrowRequest("13800000003", STUDENT, "B1");
        var expected = new BorrowRecord("13800000003", "B1", 14);

        assertEquals(expected, mailApp.service.borrow(request));
        assertTrue(client.calls().isEmpty());
        assertEquals(expected, smsApp.service.borrow(request));

        String message = "借阅成功:B1:借期14天";
        assertEquals(List.of(new EmailNoticeSender.Email("13800000003", message)), email.sent());
        assertEquals(List.of(new LegacySmsClient.Call("13800000003", message)), client.calls());
        assertEquals(List.of(expected), smsApp.records.records());
        assertEquals(List.of(new BorrowSucceededEvent(expected)), smsApp.published);
        assertEquals(smsApp.published, smsApp.audit.events());
    }
}
