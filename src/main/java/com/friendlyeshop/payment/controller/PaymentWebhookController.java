package com.friendlyeshop.payment.controller;

import com.friendlyeshop.payment.model.dto.PaymentWebhookRequest;
import com.friendlyeshop.payment.model.dto.PaymentWebhookResponse;
import com.friendlyeshop.payment.service.PaymentWebhookService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/webhooks")
public class PaymentWebhookController {

    private final PaymentWebhookService webhookService;

    public PaymentWebhookController(PaymentWebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/{provider}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PaymentWebhookResponse receive(
            @PathVariable String provider, @Valid @RequestBody PaymentWebhookRequest request) {
        return webhookService.accept(provider, request);
    }
}
