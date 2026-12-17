package edu.whu.minispring.demo.library;

import java.util.ArrayList;
import java.util.List;

public final class EmailNoticeSender implements NoticeSender {
    public record Email(String recipient, String message) {}

    private final List<Email> sent = new ArrayList<>();

    @Override
    public void send(String recipient, String message) {
        sent.add(new Email(recipient, message));
    }

    public List<Email> sent() {
        return List.copyOf(sent);
    }
}

