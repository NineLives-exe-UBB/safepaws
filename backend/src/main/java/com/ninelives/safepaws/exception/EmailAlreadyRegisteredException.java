package com.ninelives.safepaws.exception;

import org.springframework.http.HttpStatus;

/**
 * 409 at register: an account with this email already exists.
 */
public class EmailAlreadyRegisteredException extends ApiException {

    public EmailAlreadyRegisteredException() {
        super(HttpStatus.CONFLICT, "Email is already registered");
    }
}
