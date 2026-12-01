package com.friendlyeshop.payment.messaging.kafka.codec;

import com.friendlyeshop.payment.messaging.kafka.model.dto.PaymentEvent;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class PaymentEventCodec {

    private final JsonMapper jsonMapper;

    public PaymentEventCodec(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public String encode(PaymentEvent event) {
        return jsonMapper.writeValueAsString(event);
    }
}
