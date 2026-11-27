package com.cache.proxy.server;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;

public class RequestHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        String method = exchange.getRequestMethod();
        URI uri = exchange.getRequestURI();
        Headers headers = exchange.getRequestHeaders();

        InputStream inputStream = exchange.getRequestBody();
        byte[] requestBytes = inputStream.readAllBytes();
        String requestBody = new String(requestBytes, StandardCharsets.UTF_8);

        System.out.println("Method: " + method);
        System.out.println("URI: " + uri);
        System.out.println("Headers: " + headers);
        System.out.println("Body: " + requestBody);

        String response = "Proxy server is running!";
        byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(200, responseBytes.length);
        exchange.getResponseBody().write(responseBytes);
        exchange.close();
    }
}
