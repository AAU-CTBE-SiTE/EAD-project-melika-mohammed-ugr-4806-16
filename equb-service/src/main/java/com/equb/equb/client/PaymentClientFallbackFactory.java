package com.equb.equb.client;

import com.equb.equb.exception.PaymentServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

// Runs after every failed call. It never guesses who has paid, so nobody is paid out by mistake.
@Component
public class PaymentClientFallbackFactory implements FallbackFactory<PaymentClient> {

    private static final Logger log = LoggerFactory.getLogger(PaymentClientFallbackFactory.class);

    @Override
    public PaymentClient create(Throwable cause) {
        return (equbId, round) -> {
            // The client sees only a short message, so the real reason must be in the log.
            log.warn("Call to payment-service failed: {}", cause.toString());
            throw new PaymentServiceUnavailableException(cause);
        };
    }
}
