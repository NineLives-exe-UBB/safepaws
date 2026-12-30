package com.ninelives.safepaws.exception;

import org.springframework.http.HttpStatus;

/**
 * A demo card payment that did not go through: 400 for wrong card details or an expired card,
 * 402 for a declined card or not enough funds.
 */
public class PaymentException extends ApiException {

    public PaymentException(HttpStatus status, String message) {
        super(status, message);
    }
}
