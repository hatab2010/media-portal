package ru.urfu.portal.application;

import java.util.function.Supplier;

public interface UnitOfWork {
    <T> T read(Supplier<T> operation);
    <T> T write(Supplier<T> operation);
    void write(Runnable operation);
}
