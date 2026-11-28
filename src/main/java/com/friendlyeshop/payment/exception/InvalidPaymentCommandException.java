package com.friendlyeshop.payment.exception;

public class InvalidPaymentCommandException extends RuntimeException {

    public InvalidPaymentCommandException(String message) {
        super(message);
    }

    public InvalidPaymentCommandException(String message, Throwable cause) {
        super(message, cause);
    }
}
