package com.ninelives.safepaws.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * One of the 41 Romanian counties or Bucharest, ignoring case and diacritics. Null and blank are valid,
 * so a missing county only gets its "is required" message.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RomanianCountyValidator.class)
public @interface RomanianCounty {

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
