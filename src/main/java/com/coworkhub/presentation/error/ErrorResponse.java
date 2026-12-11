package com.coworkhub.presentation.error;

import java.time.Instant;

public record ErrorResponse(String error, String codigo, String timestamp) {

    public static ErrorResponse of(String error, String codigo) {
        return new ErrorResponse(error, codigo, Instant.now().toString());
    }
}
