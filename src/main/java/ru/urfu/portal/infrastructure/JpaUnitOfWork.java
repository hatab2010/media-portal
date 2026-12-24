package ru.urfu.portal.infrastructure;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.urfu.portal.application.UnitOfWork;

import java.util.function.Supplier;

@Component
@Transactional
public class JpaUnitOfWork implements UnitOfWork {
    @Override
    @Transactional(readOnly = true)
    public <T> T read(Supplier<T> operation) {
        return operation.get();
    }

    @Override
    public <T> T write(Supplier<T> operation) {
        return operation.get();
    }

    @Override
    public void write(Runnable operation) {
        operation.run();
    }
}
