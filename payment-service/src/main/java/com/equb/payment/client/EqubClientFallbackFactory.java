package com.equb.payment.client;

import com.equb.payment.exception.EqubNotFoundException;
import com.equb.payment.exception.EqubServiceUnavailableException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

// Runs after every failed call, also after a 404. It never guesses an answer, it only chooses the right error.
@Component
public class EqubClientFallbackFactory implements FallbackFactory<EqubClient> {

    private static final Logger log = LoggerFactory.getLogger(EqubClientFallbackFactory.class);

    @Override
    public EqubClient create(Throwable cause) {
        return id -> {
            // equb-service works and says that the equb does not exist.
            if (cause instanceof FeignException.NotFound) {
                throw new EqubNotFoundException(id);
            }
            // The client sees only a short message, so the real reason must be in the log.
            log.warn("Call to equb-service failed: {}", cause.toString());
            throw new EqubServiceUnavailableException(cause);
        };
    }
}
