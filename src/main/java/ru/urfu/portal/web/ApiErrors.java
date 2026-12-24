package ru.urfu.portal.web;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import ru.urfu.portal.application.NotFound;
import ru.urfu.portal.application.Popularity;

import java.util.LinkedHashMap;
import java.util.Map;

@Order(0)
@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(Popularity.Unavailable.class)
    ProblemDetail unavailable(Popularity.Unavailable error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, error.getMessage());
    }

    @ExceptionHandler(NotFound.class)
    ProblemDetail missing(NotFound error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalid(MethodArgumentNotValidException error) {
        var problem = badRequest("Проверьте значения полей");
        Map<String, String> fields = new LinkedHashMap<>();
        error.getFieldErrors().forEach(e -> fields.putIfAbsent(e.getField(), e.getDefaultMessage()));
        problem.setProperty("fields", fields);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail malformed() {
        return badRequest("Проверьте JSON, типы данных и названия полей");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail parameter(MethodArgumentTypeMismatchException error) {
        return badRequest("Неверное значение параметра " + error.getName());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail businessRule(IllegalArgumentException error) {
        return badRequest(error.getMessage());
    }

    private ProblemDetail badRequest(String detail) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    }
}
