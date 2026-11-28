package com.cache.proxy.http;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class HopByHopHeaders {

    private static final Set<String> STANDARD_HEADERS = Set.of(
            "connection",
            "keep-alive",
            "proxy-authenticate",
            "proxy-authorization",
            "proxy-connection",
            "te",
            "trailer",
            "transfer-encoding",
            "upgrade",
            "host",
            "content-length",
            "expect"
    );

    public static Set<String> getExcludedHeaders(Map<String, List<String>> headers) {
        Set<String> excluded = new HashSet<>(STANDARD_HEADERS);
        headers.forEach((key, values) -> {
            if (key.equalsIgnoreCase("Connection")) {
                values.forEach(value -> {
                    for (String token : value.split(",")) {
                        excluded.add(token.trim().toLowerCase(Locale.ROOT));
                    }
                });
            }
        });
        return excluded;
    }
}
