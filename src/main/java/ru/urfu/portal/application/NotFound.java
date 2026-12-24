package ru.urfu.portal.application;

public class NotFound extends RuntimeException {
    public NotFound(String message) {
        super(message);
    }
}
