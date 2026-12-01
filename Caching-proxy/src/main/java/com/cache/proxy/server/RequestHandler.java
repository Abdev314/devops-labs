package com.cache.proxy.server;

import com.cache.proxy.logging.ServerLogger;
import com.cache.proxy.cache.Cache;
import com.cache.proxy.cache.CachedResponse;
import com.cache.proxy.client.OriginClient;
import com.cache.proxy.http.HopByHopHeaders;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class RequestHandler implements HttpHandler {

    private final OriginClient originClient;
    private final Cache cache;

    public RequestHandler(OriginClient originClient, Cache cache) {
        this.originClient = originClient;
        this.cache = cache;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        URI uri = exchange.getRequestURI();
        String method = exchange.getRequestMethod();

        if (hasInvalidHeaders(exchange)) {
            sendErrorResponse(exchange, 400, "Bad Request");
            return;
        }

        String path = uri.getRawPath();
        if (path == null || !path.startsWith("/")) {
            sendErrorResponse(exchange, 400, "Bad Request");
            return;
        }
        ServerLogger.info(method + " " + path + " received");

        if (!method.equalsIgnoreCase("GET")) {
            byte[] requestBody = exchange.getRequestBody().readAllBytes();

            HttpRequest request = originClient.buildRequest(uri, method, requestBody, exchange.getRequestHeaders());

            HttpResponse<byte[]> response = fetchFromOrigin(exchange, request);
            if (response == null) {
                return;
            }
            sendOriginResponse(exchange, response);
            return;
        }

        String cacheKey = uri.toString();
        CachedResponse cachedResponse = cache.get(cacheKey, exchange.getRequestHeaders());
        if (cachedResponse != null) {
            ServerLogger.info("Cache HIT: " + path);
        } else {
            ServerLogger.info("Cache MISS: " + path);
        }

        // CACHE HIT
        if (cachedResponse != null) {
            if (!requiresRevalidation(cachedResponse)) {
                ServerLogger.info("Serving cached response: " + path);
                sendCachedResponse(exchange, cachedResponse);
                return;
            }

            String etag = getHeaderValue(cachedResponse.getHeaders(), "ETag");

            String lastModified = getHeaderValue(cachedResponse.getHeaders(), "Last-Modified");
            HttpRequest conditionalRequest =
                    originClient.buildConditionalRequest(
                            uri,
                            etag,
                            lastModified,
                            exchange.getRequestHeaders()
                    );

            HttpResponse<byte[]> validationResponse = fetchFromOrigin(exchange, conditionalRequest);
            if (validationResponse == null) {
                return;
            }

            // RESOURCE HAS NOT CHANGED
            if (validationResponse.statusCode() == 304) {
                ServerLogger.info("Cache revalidated: " + path + " (304 Not Modified)");
                sendCachedResponse(exchange, cachedResponse);
                return;
            }

            // RESOURCE HAS CHANGED
            if (validationResponse.statusCode() == 200) {
                ServerLogger.info("Cached resource updated: " + path);
                CachedResponse updated = new CachedResponse(
                        validationResponse.statusCode(),
                        validationResponse.headers().map(),
                        validationResponse.body(),
                        exchange.getRequestHeaders()
                );
                cache.remove(cacheKey, cachedResponse);

                if (isCacheable(validationResponse)) {
                    cache.put(cacheKey, updated);
                    ServerLogger.info("Updated response cached: " + path);
                } else {
                    ServerLogger.info("Updated response not cacheable: " + path);
                }
                sendOriginResponse(exchange, validationResponse);
                return;
            }

            // OTHER RESPONSE STATUS
            cache.remove(cacheKey, cachedResponse);
            sendOriginResponse(exchange, validationResponse);
            return;
        }

        // CACHE MISS
        HttpRequest request = originClient.buildRequest(uri, "GET", new byte[0], exchange.getRequestHeaders());
        HttpResponse<byte[]> response = fetchFromOrigin(exchange, request);
        if (response == null) {
            return;
        }

        CachedResponse cached = new CachedResponse(
                response.statusCode(),
                response.headers().map(),
                response.body(),
                exchange.getRequestHeaders()
        );

        if (isCacheable(response)) {
            cache.put(cacheKey, cached);
            ServerLogger.info("Response cached: " + path);
        } else {
            ServerLogger.info("Response not cached: " + path);
        }
        sendOriginResponse(exchange, response);
    }

    private HttpResponse<byte[]> fetchFromOrigin(HttpExchange exchange, HttpRequest request) throws IOException {
        try {
            HttpResponse<byte[]> response = originClient.sendRequest(request);
            ServerLogger.info("Origin response: " + response.statusCode() + " " + response.uri());
            return response;

        } catch (HttpTimeoutException e) {
            ServerLogger.warn("Origin request timed out");
            sendErrorResponse(exchange, 504, "Gateway Timeout");

        } catch (IOException e) {
            ServerLogger.error("Could not connect to origin: " + e.getMessage());
            sendErrorResponse(exchange, 502, "Bad Gateway");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ServerLogger.warn("Origin request interrupted");
            sendErrorResponse(exchange, 503, "Service Unavailable");
        }
        return null;
    }

    private void sendErrorResponse(HttpExchange exchange, int statusCode, String message) throws IOException {
        ServerLogger.error(statusCode + " " + message);
        byte[] body = message.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private boolean hasInvalidHeaders(HttpExchange exchange) {
        return exchange.getRequestHeaders().entrySet().stream()
                .anyMatch(entry ->
                        entry.getKey() == null
                                || entry.getKey().isBlank()
                                || entry.getValue() == null
                                || entry.getValue().stream().anyMatch(Objects::isNull)
                );
    }

    private boolean isCacheable(HttpResponse<byte[]> response) {

        if (response.statusCode() != 200) {
            return false;
        }

        // Vary: * responses must not be stored.
        for (String vary : response.headers().allValues("Vary")) {
            for (String value : vary.split(",")) {
                if (value.trim().equals("*")) {
                    return false;
                }
            }
        }

        String cacheControl = response.headers()
                .firstValue("Cache-Control")
                .orElse(null);

        if (cacheControl == null) {
            return true;
        }

        for (String directive : cacheControl.split(",")) {
            if (directive.trim().equalsIgnoreCase("no-store")
                    || directive.trim().equalsIgnoreCase("private")) {
                return false;
            }
        }
        return true;
    }

    private boolean requiresRevalidation(CachedResponse response) {

        String cacheControl = getHeaderValue(
                response.getHeaders(), "Cache-Control"
        );
        if (cacheControl == null) {
            return false;
        }

        return hasNoCacheDirective(cacheControl);
    }

    private boolean hasNoCacheDirective(String cacheControl) {

        for (String value : cacheControl.split(",")) {
            if (value.trim().equalsIgnoreCase("no-cache")) {
                return true;
            }
        }
        return false;
    }

    private String getHeaderValue(
            java.util.Map<String, java.util.List<String>> headers,
            String headerName
    ) {
        return headers.entrySet()
                .stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(headerName))
                .flatMap(entry -> entry.getValue().stream())
                .findFirst()
                .orElse(null);
    }

    private void sendCachedResponse(
            HttpExchange exchange,
            CachedResponse response
    ) throws IOException {
        Headers responseHeaders = exchange.getResponseHeaders();
        Set<String> excludedHeaders = HopByHopHeaders.getExcludedHeaders(response.getHeaders());
        response.getHeaders().forEach((key, values) -> {
            if (!excludedHeaders.contains(key.toLowerCase(Locale.ROOT))
                    && !key.equalsIgnoreCase("content-length")
                    && !key.startsWith(":")) {
                responseHeaders.put(key, values);
            }
        });
        responseHeaders.set("X-Cache", "HIT");

        byte[] body = response.getBody();

        exchange.sendResponseHeaders(response.getStatusCode(), body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private void sendOriginResponse(HttpExchange exchange, HttpResponse<byte[]> response) throws IOException {

        Headers responseHeaders = exchange.getResponseHeaders();
        Set<String> excludedHeaders = HopByHopHeaders.getExcludedHeaders(response.headers().map());

        response.headers().map().forEach((key, values) -> {
            if (!excludedHeaders.contains(key.toLowerCase(Locale.ROOT))
                    && !key.equalsIgnoreCase("content-length")
                    && !key.startsWith(":")) {
                responseHeaders.put(key, values);
            }
        });

        responseHeaders.set("X-Cache", "MISS");

        byte[] body = response.body();

        exchange.sendResponseHeaders(response.statusCode(), body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }
}
