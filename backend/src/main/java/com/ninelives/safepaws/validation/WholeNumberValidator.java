package com.ninelives.safepaws.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.math.BigDecimal;

/**
 * Checks {@link WholeNumber}: 5 and 5.00 pass, 5.5 does not. An empty value passes.
 */
public class WholeNumberValidator implements ConstraintValidator<WholeNumber, Number> {

    @Override
    public boolean isValid(Number value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().scale() <= 0;
        }
        return value.doubleValue() % 1 == 0;
    }
}
