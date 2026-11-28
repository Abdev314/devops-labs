package com.cache.proxy.client;

import com.cache.proxy.config.ProxyConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

public class OriginClient {

    private HttpClient client;
    private String origin;

    public OriginClient(ProxyConfig config) {
        client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        origin = config.getOrigin();
    }

    public HttpRequest buildRequest(
            URI requestUri,
            String method,
            byte[] body,
            Map<String, List<String>> headers
    ) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(origin + requestUri))
                .method(method, HttpRequest.BodyPublishers.ofByteArray(body));
        headers.forEach((key, values) -> {
            if (!key.equalsIgnoreCase("Host")
                    && !key.equalsIgnoreCase("Content-Length")
                    && !key.equalsIgnoreCase("Connection")) {
                values.forEach(value -> builder.header(key, value));
            }
        });
        return builder.build();
    }

    public HttpResponse<byte[]> sendRequest(HttpRequest request)
        throws IOException, InterruptedException {
        return client.send(request, HttpResponse.BodyHandlers.ofByteArray());
    }

    public HttpRequest buildConditionalRequest(URI requestUri, String etag, String lastModified) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(origin + requestUri))
                .GET();

        if (etag != null) {
            builder.header("If-None-Match", etag);
        } else if (lastModified != null) {
            builder.header("If-Modified-Since", lastModified);
        }

        return builder.build();
    }
}