package com.equb.equb.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

// Spring writes the code of this interface. The name is the one in Eureka, so no address is needed here.
@FeignClient(name = "payment-service", fallbackFactory = PaymentClientFallbackFactory.class)
public interface PaymentClient {

    @GetMapping("/internal/payments/summary")
    PaymentSummaryResponse summary(@RequestParam("equbId") Long equbId, @RequestParam("round") int round);
}
