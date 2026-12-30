package com.equb.payment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// Spring writes the code of this interface. The name is the one in Eureka, so no address is needed here.
@FeignClient(name = "equb-service", fallbackFactory = EqubClientFallbackFactory.class)
public interface EqubClient {

    @GetMapping("/internal/equbs/{id}/current-round")
    CurrentRoundResponse currentRound(@PathVariable("id") Long id);
}
