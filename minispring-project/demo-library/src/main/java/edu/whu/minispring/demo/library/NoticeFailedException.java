package edu.whu.minispring.demo.library;

public final class NoticeFailedException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public NoticeFailedException(String message) {
        super(message);
    }
}

