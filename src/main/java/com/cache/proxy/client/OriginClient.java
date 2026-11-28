package com.cache.proxy.client;

import com.cache.proxy.config.ProxyConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class OriginClient {

    private HttpClient client;
    private String origin;

    public OriginClient(ProxyConfig config) {
        client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        origin = config.getOrigin();
    }

    public HttpRequest buildRequest(URI requestUri) {
        return HttpRequest.newBuilder()
                .uri(URI.create(origin + requestUri))
                .GET()
                .build();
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