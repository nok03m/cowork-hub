package com.coworkhub.business.exception;

import org.springframework.http.HttpStatus;

public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String codigo, String message) {
        super(HttpStatus.CONFLICT, codigo, message);
    }
}
