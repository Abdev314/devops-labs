package com.cache.proxy.cache;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Cache {

    private final long ttl;
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, CachedResponse>> storage = new ConcurrentHashMap<>();

    public Cache(long ttl) {
        this.ttl = ttl;
    }

    public void put(String key, CachedResponse response) {
        if (response.hasVaryStar()) {return;}

        storage.computeIfAbsent(key, ignored -> new ConcurrentHashMap<>()).put(response.getVariantKey(), response);
    }

    public CachedResponse get(String key, Map<String, java.util.List<String>> requestHeaders) {
        ConcurrentHashMap<String, CachedResponse> variants = storage.get(key);
        if (variants == null) {
            return null;
        }

        CachedResponse matchingResponse = null;

        for (Map.Entry<String, CachedResponse> entry : variants.entrySet()) {
            CachedResponse response = entry.getValue();
            if (isExpired(response)) {
                variants.remove(entry.getKey(), response);
                continue;
            }
            if (response.matchesRequest(requestHeaders)) {
                if (matchingResponse == null
                        || response.getCachedAt() > matchingResponse.getCachedAt()) {
                    matchingResponse = response;
                }
            }
        }

        if (variants.isEmpty()) {
            storage.remove(key, variants);
        }
        return matchingResponse;
    }

    public void remove(String key) {
        storage.remove(key);
    }

    public void remove(String key, CachedResponse response) {
        ConcurrentHashMap<String, CachedResponse> variants = storage.get(key);
        if (variants == null) {
            return;
        }

        variants.remove(response.getVariantKey(), response);
        if (variants.isEmpty()) {
            storage.remove(key, variants);
        }
    }

    public void clear() {
        storage.clear();
    }
    private boolean isExpired(CachedResponse response) {
        return System.currentTimeMillis() - response.getCachedAt() >= ttl;
    }
}
