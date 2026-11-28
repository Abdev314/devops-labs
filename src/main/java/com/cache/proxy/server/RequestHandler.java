package com.cache.proxy.server;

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
import java.util.Locale;
import java.util.Set;

public class RequestHandler implements HttpHandler {

    private final OriginClient originClient;
    private final Cache cache;

    public RequestHandler (OriginClient originClient, Cache cache) {
        this.originClient = originClient;
        this.cache = cache;
    }
    @Override
    public void handle(HttpExchange exchange) throws IOException {

        URI uri = exchange.getRequestURI();

        String method = exchange.getRequestMethod();
        if (!method.equalsIgnoreCase("GET")) {
            byte[] requestBody = exchange.getRequestBody().readAllBytes();
            HttpRequest request = originClient.buildRequest(uri, method, requestBody, exchange.getRequestHeaders());
            HttpResponse<byte[]> response;
            try {
                response = originClient.sendRequest(request);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Request interrupted", e);
            }
            sendOriginResponse(exchange, response);
            return;
        }

        String cacheKey = uri.toString();
        CachedResponse cachedResponse = cache.get(cacheKey);
        if (cachedResponse != null) {
            if (!requiresRevalidation(cachedResponse)) {
                sendCachedResponse(exchange, cachedResponse);
                return;
            }

            String etag = cachedResponse.getHeaders()
                    .entrySet()
                    .stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase("ETag"))
                    .flatMap(entry -> entry.getValue().stream())
                    .findFirst()
                    .orElse(null);

            String lastModified = cachedResponse.getHeaders()
                    .entrySet()
                    .stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase("Last-Modified"))
                    .flatMap(entry -> entry.getValue().stream())
                    .findFirst()
                    .orElse(null);

            HttpRequest conditionalRequest = originClient.buildConditionalRequest(uri, etag, lastModified);
            HttpResponse<byte[]> validationResponse;
            try {
                validationResponse = originClient.sendRequest(conditionalRequest);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Request interrupted", e);
            }
            if (validationResponse.statusCode() == 304) {
                sendCachedResponse(exchange, cachedResponse);
                return;
            }
            if (validationResponse.statusCode() == 200) {
                CachedResponse updated = new CachedResponse(
                        validationResponse.statusCode(),
                        validationResponse.headers().map(),
                        validationResponse.body()
                );
                if (isCacheable(validationResponse)) {
                    cache.put(cacheKey, updated);
                } else {
                    cache.remove(cacheKey);
                }
                sendOriginResponse(exchange, validationResponse);
                return;
            }
            cache.remove(cacheKey);
            sendOriginResponse(exchange, validationResponse);
        }
        else  {
            HttpRequest request = originClient.buildRequest(uri, "GET", new byte[0], exchange.getRequestHeaders());
            HttpResponse<byte[]> response;
            try {
                response = originClient.sendRequest(request);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Request interrupted", e);
            }
            CachedResponse cached = new CachedResponse(
                    response.statusCode(),
                    response.headers().map(),
                    response.body()
            );
            if (isCacheable(response)) {
                cache.put(cacheKey, cached);
            }
            sendOriginResponse(exchange, response);
        }
    }
    private boolean isCacheable(HttpResponse<byte[]> response) {
        if (response.statusCode() != 200) {
            return false;
        }
        String cacheControl = response.headers()
                .firstValue("cache-Control")
                .orElse(null);
        if (cacheControl == null) { return true; }
        for (String directive : cacheControl.split(",")) {
            if (directive.trim().equalsIgnoreCase("no-store")
                    || directive.trim().equalsIgnoreCase("private")) {
                return false;
            }
        }
        return true;
    }

    private boolean requiresRevalidation(CachedResponse response) {
        String cacheControl = response.getHeaders()
                .entrySet()
                .stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase("Cache-Control"))
                .flatMap(entry -> entry.getValue().stream())
                .findFirst()
                .orElse(null);
        if (cacheControl == null) {
            return false;
        }
        return hasNoCacheDirective(cacheControl);    }

    private boolean hasNoCacheDirective(String cacheControl) {
        for (String value : cacheControl.split(",")) {
            if (value.trim().equalsIgnoreCase("no-cache")) {
                return true;
            }
        }
        return false;
    }

    private void sendCachedResponse(HttpExchange exchange, CachedResponse response) throws IOException {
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
