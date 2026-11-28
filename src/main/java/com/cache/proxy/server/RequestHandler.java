package com.cache.proxy.server;

import com.cache.proxy.client.OriginClient;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class RequestHandler implements HttpHandler {

    private OriginClient originClient;

    public RequestHandler (OriginClient originClient) { this.originClient = originClient; }
    @Override
    public void handle(HttpExchange exchange) throws IOException {

        String method = exchange.getRequestMethod();
        URI uri = exchange.getRequestURI();

        HttpRequest request = originClient.buildRequest(uri);
        HttpResponse<String> response;
        try {
            response = originClient.sendRequest(request);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", e);
        }
        System.out.println("Origin headers: " + response.headers());

        Headers headers = exchange.getRequestHeaders();
        InputStream inputStream = exchange.getRequestBody();
        byte[] requestBytes = inputStream.readAllBytes();
        String requestBody = new String(requestBytes, StandardCharsets.UTF_8);

        System.out.println("Method: " + method);
        System.out.println("URI: " + uri);
        System.out.println("Headers: " + headers);
        System.out.println("Body: " + requestBody);

        String responseBody = response.body();
        byte[] responseBytes = responseBody.getBytes(StandardCharsets.UTF_8);

        Headers responseHeaders = exchange.getResponseHeaders();
        response.headers().map().forEach((key, values) -> {
            if (!key.equalsIgnoreCase("content-length")) {
                responseHeaders.put(key, values);
            }
        });
        exchange.sendResponseHeaders(response.statusCode(), responseBytes.length);
        exchange.getResponseBody().write(responseBytes);
        exchange.close();
    }
}
