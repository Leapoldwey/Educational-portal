package org.example.tutorservice.validate.annotation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import org.example.tutorservice.validate.validator.BirthDateValidator;

import java.lang.annotation.*;

@Target(value = {ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = BirthDateValidator.class)
@Documented
public @interface ValidBirthDate {
    String message() default "Incorrect date of birth";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
    int minAge() default 16;
    int maxAge() default 100;
}
