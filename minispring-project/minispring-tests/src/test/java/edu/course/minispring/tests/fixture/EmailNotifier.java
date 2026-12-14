package edu.course.minispring.tests.fixture;

public class EmailNotifier implements Notifier {

    public EmailNotifier() {
    }

    @Override
    public String channel() {
        return "email";
    }
}
