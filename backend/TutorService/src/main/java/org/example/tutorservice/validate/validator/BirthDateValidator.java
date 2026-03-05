package org.example.tutorservice.validate.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.example.tutorservice.validate.annotation.ValidBirthDate;

import java.time.LocalDate;
import java.time.Period;

public class BirthDateValidator implements ConstraintValidator<ValidBirthDate, LocalDate> {
    private int minAge;
    private int maxAge;

    @Override
    public void initialize(ValidBirthDate annotation) {
        this.minAge = annotation.minAge();
        this.maxAge = annotation.maxAge();
    }

    @Override
    public boolean isValid(LocalDate birthDate, ConstraintValidatorContext ctx) {
        if (birthDate == null) {
            return true;
        }
        LocalDate now = LocalDate.now();

        if (birthDate.isAfter(now)) {
            return false;
        }
        int age = Period.between(birthDate, now).getYears();

        return age >= minAge && age <= maxAge;
    }
}
