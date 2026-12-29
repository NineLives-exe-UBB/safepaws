package com.ninelives.safepaws.validation;

import com.ninelives.safepaws.model.RomanianCounties;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Checks {@link RomanianCounty}. An empty value passes; {@code @NotBlank} reports it.
 */
public class RomanianCountyValidator implements ConstraintValidator<RomanianCounty, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || value.isBlank() || RomanianCounties.officialName(value).isPresent();
    }
}
