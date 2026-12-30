package com.equb.payment;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

// Stands in for equb-service: a small real HTTP server, so Feign sends real requests over the network.
// It knows only equb 5. Every other id gives 404, as in the real service.
public final class EqubServiceStub {

    public static final String ACTIVE_ROUND_1 = """
            {"equbStatus": "ACTIVE", "roundNo": 1, "roundStatus": "COLLECTING",
             "contributionAmount": 500.00, "member": true}
            """;

    private final HttpServer server;
    private final List<String> authorizationHeaders = new CopyOnWriteArrayList<>();
    private volatile int status;
    private volatile String body;
    private volatile long delayMillis;

    public EqubServiceStub() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.setExecutor(Executors.newCachedThreadPool(task -> {
            Thread thread = new Thread(task, "equb-service-stub");
            thread.setDaemon(true);
            return thread;
        }));
        server.createContext("/", this::answer);
        server.start();
        reset();
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public void reset() {
        answerWith(200, ACTIVE_ROUND_1);
        delayMillis = 0;
        authorizationHeaders.clear();
    }

    public void answerWith(int status, String body) {
        this.status = status;
        this.body = body;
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
        boolean known = exchange.getRequestURI().getPath().equals("/internal/equbs/5/current-round");
        byte[] bytes = (known ? body : "{\"status\": 404}").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(known ? status : 404, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
