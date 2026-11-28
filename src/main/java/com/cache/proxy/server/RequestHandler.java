package com.cache.proxy.server;

import com.cache.proxy.cache.Cache;
import com.cache.proxy.cache.CachedResponse;
import com.cache.proxy.client.OriginClient;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class RequestHandler implements HttpHandler {

    private OriginClient originClient;
    private final Cache cache;

    public RequestHandler (OriginClient originClient, Cache cache) {
        this.originClient = originClient;
        this.cache = cache;
    }
    @Override
    public void handle(HttpExchange exchange) throws IOException {

        URI uri = exchange.getRequestURI();

        String cacheKey = uri.toString();
        CachedResponse cachedResponse = cache.get(cacheKey);
        if (cachedResponse != null) {
            Headers responseHeaders = exchange.getResponseHeaders();
            cachedResponse.getHeaders().forEach((key, values) -> {
                if (!key.equalsIgnoreCase("content-length")) {
                    responseHeaders.put(key, values);
                }
            });
            responseHeaders.set("X-Cache", "HIT");
            byte[] body = cachedResponse.getBody();
            exchange.sendResponseHeaders(cachedResponse.getStatusCode(), body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        }
        else  {
            HttpRequest request = originClient.buildRequest(uri);
            HttpResponse<byte[]> response;
            try {
                response = originClient.sendRequest(request);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Request interrupted", e);
            }
            System.out.println("Origin headers: " + response.headers());
            CachedResponse cached = new CachedResponse(
                    response.statusCode(),
                    response.headers().map(),
                    response.body()
            );
            cache.put(cacheKey, cached);

            Headers responseHeaders = exchange.getResponseHeaders();
            response.headers().map().forEach((key, values) -> {
                if (!key.equalsIgnoreCase("content-length")) {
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
}
