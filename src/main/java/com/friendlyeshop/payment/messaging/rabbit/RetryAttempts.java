package com.friendlyeshop.payment.messaging.rabbit;

import java.util.List;
import java.util.Map;
import org.springframework.amqp.core.Message;

public final class RetryAttempts {

    public static final int MAX_ATTEMPTS = 5;

    private RetryAttempts() {
    }

    public static int currentAttempt(Message message, String retryQueue) {
        List<Map<String, ?>> deaths = message.getMessageProperties().getXDeathHeader();
        long retries = 0;
        if (deaths != null) {
            for (Map<String, ?> death : deaths) {
                if (retryQueue.equals(death.get("queue"))) {
                    retries += deathCount(death);
                }
            }
        }
        return (int) Math.min(retries + 1, Integer.MAX_VALUE);
    }

    private static long deathCount(Map<String, ?> death) {
        Object count = death.get("count");
        return count instanceof Number number ? number.longValue() : 1L;
    }
}
