package com.example.demo.dtos.validators;


import com.example.demo.dtos.validators.annotation.AgeLimit;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class AgeValidator implements ConstraintValidator<AgeLimit, Number> {
    private double min;
    @Override public void initialize(AgeLimit ann) { this.min = ann.value(); }
    @Override public boolean isValid(Number value, ConstraintValidatorContext ctx) {
        if (value == null) return true; // let @NotNull enforce presence
        return value.doubleValue() > min;
    }
}


