package com.friendlyeshop.payment.exception;

public class PaymentPublishException extends RuntimeException {

    public PaymentPublishException(String message) {
        super(message);
    }

    public PaymentPublishException(String message, Throwable cause) {
        super(message, cause);
    }
}
