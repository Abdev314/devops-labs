package com.cache.proxy.client;

import com.cache.proxy.config.ProxyConfig;
import com.cache.proxy.http.HopByHopHeaders;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

public class OriginClient {

    private HttpClient client;
    private String origin;

    public OriginClient(ProxyConfig config) {
        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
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
                .timeout(Duration.ofSeconds(10))
                .method(method, HttpRequest.BodyPublishers.ofByteArray(body));

        Set<String> excludedHeaders = HopByHopHeaders.getExcludedHeaders(headers);
        headers.forEach((key, values) -> {
            if (!excludedHeaders.contains(key.toLowerCase(Locale.ROOT))) {
                values.forEach(value -> builder.header(key, value));
            }
        });
        return builder.build();
    }

    public HttpResponse<byte[]> sendRequest(HttpRequest request)
        throws IOException, InterruptedException {
        return client.send(request, HttpResponse.BodyHandlers.ofByteArray());
    }


    public HttpRequest buildConditionalRequest(
            URI requestUri,
            String etag,
            String lastModified,
            Map<String, List<String>> headers
    ) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(origin + requestUri))
                .timeout(Duration.ofSeconds(10))
                .GET();

        Set<String> excludedHeaders = HopByHopHeaders.getExcludedHeaders(headers);

        headers.forEach((key, values) -> {
            String lowerKey = key.toLowerCase(Locale.ROOT);

            if (!excludedHeaders.contains(lowerKey)
                    && !lowerKey.equals("if-none-match")
                    && !lowerKey.equals("if-modified-since")) {
                values.forEach(value -> builder.header(key, value));
            }
        });

        if (etag != null) {
            builder.header("If-None-Match", etag);
        } else if (lastModified != null) {
            builder.header("If-Modified-Since", lastModified);
        }

        return builder.build();
    }

}