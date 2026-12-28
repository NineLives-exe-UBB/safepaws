package com.ninelives.safepaws.exception;

import org.springframework.http.HttpStatus;

/**
 * 401 at login. The same message for a wrong email and a wrong password, so nobody can find out
 * which emails have an account.
 */
public class InvalidCredentialsException extends ApiException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }
}
