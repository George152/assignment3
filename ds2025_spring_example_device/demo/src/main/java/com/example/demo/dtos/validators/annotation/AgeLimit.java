package com.example.demo.dtos.validators.annotation;

import com.example.demo.dtos.validators.AgeValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({
        ElementType.FIELD,
        ElementType.METHOD,
        ElementType.PARAMETER,
        ElementType.ANNOTATION_TYPE,
        ElementType.TYPE_USE,
        ElementType.RECORD_COMPONENT
})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = AgeValidator.class)
public @interface AgeLimit {
    int value() default 0;                         // minimum allowed
    String message() default "value must be greater than {value}";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
