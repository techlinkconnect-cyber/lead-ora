package com.leadora.service;

public class MessagingProviderException extends RuntimeException {
    private final String code;

    public MessagingProviderException(String code) {
        super(code);
        this.code = code;
    }

    public MessagingProviderException(String code, Throwable cause) {
        super(code, cause);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
