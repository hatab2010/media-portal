package ru.urfu.portal.web;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@Pattern(regexp = "[^\\x00]*")
@ReportAsSingleViolation
public @interface NoNul {
    String message() default "Текст содержит недопустимый нулевой символ";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
