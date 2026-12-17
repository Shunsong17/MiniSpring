package edu.whu.minispring.demo.venue;

import edu.whu.minispring.demo.venue.RecordingNoticeSender.Notice;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** T14 的业务断言。此处手动装配，不验证容器、Qualifier 或代理。 */
class VenueBusinessTest {
    private final VenueStore store = new VenueStore();

    @Test
    void v01RegistersAndEmailsExactReceipt() {
        EmailNoticeSender email = new EmailNoticeSender();
        VenueOperations service = new VenueService(store, email);
        assertEquals(0, service.getRegisteredCount());

        String receipt = service.reserve("A-801", "教学楼 201", "小林");

        assertEquals(List.of("A-801:教学楼 201"), store.records());
        assertEquals("场地已登记:A-801:教学楼 201", receipt);
        assertEquals(1, service.getRegisteredCount());
        assertEquals(List.of(new Notice("小林", receipt)), email.sent());
    }

    @Test
    void savesBeforeSendingAndNotifiesBeforeReturning() {
        List<Notice> received = new ArrayList<>();
        VenueOperations service = new VenueService(store, (recipient, message) -> {
            assertEquals(List.of("B-2:报告厅"), store.records());
            received.add(new Notice(recipient, message));
        });

        String receipt = service.reserve("B-2", "报告厅", "周老师");

        assertEquals("场地已登记:B-2:报告厅", receipt);
        assertEquals(List.of(new Notice("周老师", receipt)), received);
    }

    @Test
    void campusSenderKeepsOneNoticePerRegistration() {
        CampusNoticeSender campus = new CampusNoticeSender();
        VenueOperations service = new VenueService(store, campus);

        service.reserve("A-1", "东厅", "甲");
        service.reserve("A-2", "东厅", "乙");

        assertEquals(2, service.getRegisteredCount());
        assertEquals(List.of("A-1:东厅", "A-2:东厅"), store.records());
        assertEquals(List.of(new Notice("甲", "场地已登记:A-1:东厅"),
                             new Notice("乙", "场地已登记:A-2:东厅")), campus.sent());
    }
}
