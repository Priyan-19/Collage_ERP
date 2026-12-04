package com.collegeerp.common.exception;

public class TenantMissingException extends RuntimeException {

    private final String code;

    public TenantMissingException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}