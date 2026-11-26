package com.menusifu.agent.springaial.agent;

class InvalidModelOutputException extends RuntimeException {

    InvalidModelOutputException(String message) {
        super(message);
    }

    InvalidModelOutputException(String message, Throwable cause) {
        super(message, cause);
    }
}
