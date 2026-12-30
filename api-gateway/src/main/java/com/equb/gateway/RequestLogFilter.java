package com.equb.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

// Writes one line for each request that the Gateway sends on. The line has the traceId, so a request can be
// followed from here. Only the path is written, because headers and query parameters can hold private data.
@Component
public class RequestLogFilter implements GlobalFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLogFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        log.info("{} {}", request.getMethod(), request.getURI().getRawPath());
        return chain.filter(exchange);
    }
}
