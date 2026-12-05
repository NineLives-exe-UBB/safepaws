package com.ninelives.safepaws.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The number has no decimals, e.g. 3 or 3.0 but not 2.5. Null is valid.
 * Used where a whole number is sent as JSON, which would otherwise cut 2.5 to 2 without an error.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = WholeNumberValidator.class)
public @interface WholeNumber {

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
