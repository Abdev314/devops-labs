package com.cache.proxy.cache;

import java.util.concurrent.ConcurrentHashMap;

public class Cache {

    private final long Ttl;
    public Cache(long Ttl) { this.Ttl = Ttl; }

    private final ConcurrentHashMap<String, CachedResponse> storage = new ConcurrentHashMap<>();
    public void put(String key, CachedResponse response) { storage.put(key, response); }
    public void remove(String key) { storage.remove(key); }
    public void clear() { storage.clear(); }

    public CachedResponse get(String key) {
        CachedResponse response = storage.get(key);
        if (response == null) {
            return null;
        }
        if (isExpired(response)) {
            storage.remove(key);
            return null;
        }
        return response;
    }

    private boolean isExpired(CachedResponse response) {
        return System.currentTimeMillis() - response.getCachedAt() >= Ttl;
    }







}
