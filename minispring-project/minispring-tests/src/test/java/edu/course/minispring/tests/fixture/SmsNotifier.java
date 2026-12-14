package edu.course.minispring.tests.fixture;

public class SmsNotifier implements Notifier {

    public SmsNotifier() {
    }

    @Override
    public String channel() {
        return "sms";
    }
}
