
package com.cache.proxy.server;

import com.cache.proxy.cache.Cache;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;

public class CacheManagementHandler implements HttpHandler {

    private final Cache cache;

    public CacheManagementHandler(Cache cache) { this.cache = cache; }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        if (path.equals("/cache/stats") && method.equals("GET")) {
            handleStats(exchange);
        } else if (path.equals("/cache/clear") && method.equals("POST")) {
            handleClear(exchange);
        } else if (path.equals("/cache/reset-stats") && method.equals("POST")) {
            handleResetStats(exchange);
        } else {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        }
    }

    private void handleStats(HttpExchange exchange) throws IOException {
        String response = """
                {
                    "hits": %d,
                    "misses": %d,
                    "evictions": %d
                }
                """.formatted(
                cache.getHits(),
                cache.getMisses(),
                cache.getEvictions()
        );
        sendResponse(exchange, 200, response);
    }

    private void handleClear(HttpExchange exchange) throws IOException {
        cache.clear();
        sendResponse(exchange, 200, "{\"message\":\"Cache cleared successfully\"}");
    }

    private void sendResponse(HttpExchange exchange, int status, String response) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        byte[] body = response.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(status, body.length);
        try (var output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    private void handleResetStats(HttpExchange exchange) throws IOException {
        cache.resetStats();
        sendResponse(exchange, 200, "{\"message\":\"Statistics reset successfully\"}");
    }
}
