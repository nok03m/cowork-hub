package com.coworkhub.business.exception;

import org.springframework.http.HttpStatus;

public class AuthenticationFailedException extends ApiException {

    public AuthenticationFailedException() {
        super(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid credentials");
    }
}
