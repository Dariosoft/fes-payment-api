package com.friendlyeshop.payment.messaging.rabbit.codec;

import com.friendlyeshop.payment.exception.InvalidPaymentCommandException;
import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class PaymentCommandCodec {

    private final JsonMapper jsonMapper;

    public PaymentCommandCodec(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public String encode(PaymentCommandMessage command) {
        return jsonMapper.writeValueAsString(command);
    }

    public PaymentCommandMessage decode(byte[] body) {
        JsonNode root = readObject(body);
        return new PaymentCommandMessage(
                requiredUuid(root, "attemptId"),
                requiredText(root, "provider"),
                requiredText(root, "idempotencyKey"),
                requiredUuid(root, "orderId"),
                requiredUuid(root, "tenantId"),
                requiredDecimal(root, "amount"),
                requiredText(root, "currency"),
                requiredOutcome(root),
                optionalText(root, "providerReference"),
                requiredInstant(root, "requestedAt"));
    }

    private JsonNode readObject(byte[] body) {
        if (body == null || body.length == 0) {
            throw new InvalidPaymentCommandException("Payment command payload is empty");
        }
        JsonNode root;
        try {
            root = jsonMapper.readTree(body);
        } catch (JacksonException exception) {
            throw new InvalidPaymentCommandException("Payment command is not valid JSON", exception);
        }
        if (root == null || !root.isObject()) {
            throw new InvalidPaymentCommandException("Payment command must be a JSON object");
        }
        return root;
    }

    private String requiredText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull() || !node.isString() || node.asString().isBlank()) {
            throw new InvalidPaymentCommandException("Payment command is missing " + field);
        }
        return node.asString().strip();
    }

    private String optionalText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asString();
        return value == null || value.isBlank() ? null : value.strip();
    }

    private UUID requiredUuid(JsonNode root, String field) {
        try {
            return UUID.fromString(requiredText(root, field));
        } catch (IllegalArgumentException exception) {
            throw new InvalidPaymentCommandException("Payment command has an invalid " + field, exception);
        }
    }

    private BigDecimal requiredDecimal(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull() || !node.isNumber()) {
            throw new InvalidPaymentCommandException("Payment command has an invalid " + field);
        }
        return node.decimalValue();
    }

    private Instant requiredInstant(JsonNode root, String field) {
        try {
            return Instant.parse(requiredText(root, field));
        } catch (DateTimeParseException exception) {
            throw new InvalidPaymentCommandException("Payment command has an invalid " + field, exception);
        }
    }

    private PaymentOutcome requiredOutcome(JsonNode root) {
        try {
            return PaymentOutcome.valueOf(requiredText(root, "outcome"));
        } catch (IllegalArgumentException exception) {
            throw new InvalidPaymentCommandException("Payment command has an invalid outcome", exception);
        }
    }
}
