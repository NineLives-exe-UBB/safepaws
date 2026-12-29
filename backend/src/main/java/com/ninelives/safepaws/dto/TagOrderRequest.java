package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.PaymentMethod;
import com.ninelives.safepaws.model.TagColor;
import com.ninelives.safepaws.model.TagShape;
import com.ninelives.safepaws.validation.RomanianCounty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /tag-orders. Prices are never taken from here: the backend calculates them.
 * Texts lose their spaces at the ends; an empty email means no confirmation email.
 */
public record TagOrderRequest(

        @NotBlank(message = "Pet name is required")
        @Size(max = 12, message = "Pet name must be at most 12 characters")
        String petName,

        @NotNull(message = "Shape is required")
        TagShape shape,

        @NotNull(message = "Color is required")
        TagColor color,

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be between 1 and 5")
        @Max(value = 5, message = "Quantity must be between 1 and 5")
        Integer quantity,

        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        @Size(max = 255, message = "Email must be at most 255 characters")
        @Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Email must be a valid email address")
        String email,

        // empty passes the pattern, so a missing phone only gets "Phone is required"
        @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^$|^07[0-9]{8}$",
                message = "Phone must be a Romanian mobile number: 07 followed by 8 digits")
        String phone,

        @NotBlank(message = "Address is required")
        @Size(max = 200, message = "Address must be at most 200 characters")
        String address,

        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City must be at most 100 characters")
        String city,

        @NotBlank(message = "County is required")
        @RomanianCounty(message = "County must be a Romanian county")
        String county,

        @NotBlank(message = "Postal code is required")
        @Pattern(regexp = "^$|^[0-9]{6}$", message = "Postal code must have 6 digits")
        String postalCode,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        // required only for CARD; checked by the service, and the card itself by DemoPaymentService
        CardDetails card
) {
    public TagOrderRequest {
        petName = strip(petName);
        fullName = strip(fullName);
        // optional: empty means no confirmation email
        email = email == null || email.isBlank() ? null : email.strip();
        phone = strip(phone);
        address = strip(address);
        city = strip(city);
        county = strip(county);
        postalCode = strip(postalCode);
    }

    private static String strip(String text) {
        return text == null ? null : text.strip();
    }

    /**
     * Never logs the card or the buyer's details.
     */
    @Override
    public String toString() {
        return "TagOrderRequest[redacted]";
    }
}
