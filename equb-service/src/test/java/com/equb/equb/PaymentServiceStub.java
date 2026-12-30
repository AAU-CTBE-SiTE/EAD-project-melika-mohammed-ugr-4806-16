package com.equb.equb;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

// Stands in for payment-service: a small real HTTP server, so Feign sends real requests over the network.
// As in the real service, an ADMIN gets the user ids and a USER gets only their own status.
public final class PaymentServiceStub {

    private final Map<String, List<Long>> confirmed = new ConcurrentHashMap<>();
    private final List<String> authorizationHeaders = new CopyOnWriteArrayList<>();
    private volatile int status = 200;
    private volatile long delayMillis;
    private int port;
    private HttpServer server;

    public PaymentServiceStub() {
        start();
    }

    // The first start chooses a free port. A later start uses the same one again.
    public void start() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        port = server.getAddress().getPort();
        server.setExecutor(Executors.newCachedThreadPool(task -> {
            Thread thread = new Thread(task, "payment-service-stub");
            thread.setDaemon(true);
            return thread;
        }));
        server.createContext("/internal/payments/summary", this::answer);
        server.start();
    }

    // After this, each connection is refused, the same as when payment-service is stopped.
    public void stop() {
        server.stop(0);
    }

    public String url() {
        return "http://127.0.0.1:" + port;
    }

    public void reset() {
        confirmed.clear();
        authorizationHeaders.clear();
        status = 200;
        delayMillis = 0;
    }

    public void confirm(Long equbId, int roundNo, Long... userIds) {
        confirmed.put("equbId=" + equbId + "&round=" + roundNo, List.of(userIds));
    }

    public void answerWithStatus(int status) {
        this.status = status;
    }

    public void answerAfter(long delayMillis) {
        this.delayMillis = delayMillis;
    }

    // One entry for each request. A request without the header adds the text "none".
    public List<String> authorizationHeaders() {
        return authorizationHeaders;
    }

    private void answer(HttpExchange exchange) throws IOException {
        String authorization = exchange.getRequestHeaders().getFirst("Authorization");
        authorizationHeaders.add(authorization == null ? "none" : authorization);
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        List<Long> userIds = confirmed.getOrDefault(exchange.getRequestURI().getQuery(), List.of());
        byte[] bytes = body(authorization, userIds).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(authorization == null ? 401 : status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static String body(String authorization, List<Long> userIds) {
        String count = "{\"confirmedCount\": " + userIds.size();
        if (authorization == null) {
            return "{}";
        }
        String claims = new String(Base64.getUrlDecoder().decode(authorization.split("\\.")[1]), StandardCharsets.UTF_8);
        if (claims.contains("\"role\":\"ADMIN\"")) {
            return count + ", \"confirmedUserIds\": " + userIds + "}";
        }
        boolean paid = userIds.stream().anyMatch(id -> claims.contains("\"sub\":\"" + id + "\""));
        return count + (paid ? ", \"ownStatus\": \"CONFIRMED\"}" : "}");
    }
}
