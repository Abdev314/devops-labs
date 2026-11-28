
package com.cache.proxy.cache;

import java.util.*;

public class CachedResponse {

    private final int statusCode;
    private final Map<String, List<String>> headers;
    private final byte[] body;
    private final long cachedAt;
    private final List<String> varyHeaders;
    private final Map<String, List<String>> varyRequestHeaders;

    public CachedResponse(
            int statusCode,
            Map<String, List<String>> headers,
            byte[] body,
            Map<String, List<String>> requestHeaders
    ) {
        this.statusCode = statusCode;
        this.headers = headers;
        this.body = body;
        this.cachedAt = System.currentTimeMillis();
        this.varyHeaders = extractVaryHeaders(headers);
        this.varyRequestHeaders = captureVaryHeaders(
                varyHeaders, requestHeaders
        );
    }

    public int getStatusCode() { return statusCode; }
    public Map<String, List<String>> getHeaders() { return headers; }
    public byte[] getBody() { return body; }
    public long getCachedAt() { return cachedAt; }

    public List<String> getVaryHeaders() {
        return varyHeaders;
    }

    public boolean hasVaryStar() {
        return varyHeaders.contains("*");
    }

    public boolean matchesRequest(Map<String, List<String>> requestHeaders) {
        for (String header : varyHeaders) {
            List<String> storedValues = varyRequestHeaders.get(header);
            List<String> currentValues = findHeaderValues(requestHeaders, header);
            if (!Objects.equals(storedValues, currentValues)) {
                return false;
            }
        }
        return true;
    }

    public String getVariantKey() {
        StringBuilder key = new StringBuilder();
        for (String header : varyHeaders) {
            List<String> values = varyRequestHeaders.get(header);
            key.append(header.length()).append(':').append(header);
            key.append(values.size()).append(':');
            for (String value : values) {
                key.append(value.length()).append(':').append(value);
            }
        }
        return key.toString();
    }

    private List<String> extractVaryHeaders(Map<String, List<String>> responseHeaders) {
        Set<String> names = new TreeSet<>();
        responseHeaders.forEach((key, values) -> {
            if (key.equalsIgnoreCase("Vary")) {
                for (String value : values) {
                    for (String name : value.split(",")) {
                        names.add(name.trim().toLowerCase(Locale.ROOT));
                    }
                }
            }
        });

        return List.copyOf(names);
    }

    private Map<String, List<String>> captureVaryHeaders(List<String> names, Map<String, List<String>> requestHeaders) {
        Map<String, List<String>> captured = new HashMap<>();
        for (String name : names) {
            captured.put(name, findHeaderValues(requestHeaders, name));
        }
        return captured;
    }

    private List<String> findHeaderValues(Map<String, List<String>> headers, String name) {
        for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(name)) {
                return List.copyOf(entry.getValue());
            }
        }
        return List.of();
    }
}
