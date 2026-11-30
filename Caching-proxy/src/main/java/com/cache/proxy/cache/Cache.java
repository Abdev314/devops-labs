package com.cache.proxy.cache;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class Cache {

    private final long ttl;
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, CachedResponse>> storage = new ConcurrentHashMap<>();
    private final LinkedHashMap<String, CachedResponse> accessOrder = new LinkedHashMap<>(16, 0.75f, true);
    private final int maxEntries;
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong evictions = new AtomicLong();

    public Cache(long ttl, int maxEntries) {
        this.ttl = ttl;
        this.maxEntries = maxEntries;
    }

    public long getHits() { return hits.get(); }
    public long getMisses() { return misses.get(); }
    public long getEvictions() { return evictions.get(); }

    public synchronized void put(String key, CachedResponse response) {
        if (response.hasVaryStar()) {return;}

        String variantKey = response.getVariantKey();
        storage.computeIfAbsent(key, ignore -> new ConcurrentHashMap<>()).put(variantKey, response);
        synchronized (accessOrder) {
            accessOrder.put(key + ":" + variantKey, response);
            evictIfNeeded();
        }
    }

    public synchronized CachedResponse get(String key, Map<String, java.util.List<String>> requestHeaders) {
        ConcurrentHashMap<String, CachedResponse> variants = storage.get(key);
        if (variants == null) {
            misses.incrementAndGet();
            return null;
        }

        CachedResponse matchingResponse = null;

        for (Map.Entry<String, CachedResponse> entry : variants.entrySet()) {
            CachedResponse response = entry.getValue();
            if (isExpired(response)) {
                if (variants.remove(entry.getKey(), response)) {
                    removeFromAccessOrder(key, entry.getKey());
                }
                continue;
            }
            if (response.matchesRequest(requestHeaders)) {
                if (matchingResponse == null
                        || response.getCachedAt() > matchingResponse.getCachedAt()) {
                    matchingResponse = response;
                    synchronized (accessOrder) {
                        accessOrder.get(key + ":" + entry.getKey());
                    }
                }
            }
        }
        if (matchingResponse == null) {
            misses.incrementAndGet();
        } else {
            hits.incrementAndGet();
        }
        if (variants.isEmpty()) {
            storage.remove(key, variants);
        }
        return matchingResponse;
    }

    public synchronized void remove(String key) {
        ConcurrentHashMap<String, CachedResponse> variants = storage.remove(key);
        if (variants == null) { return; }

        synchronized (accessOrder) {
            variants.keySet().forEach(variantKey ->
                    accessOrder.remove(key + ":" + variantKey));
        }
    }

    public synchronized void remove(String key, CachedResponse response) {
        ConcurrentHashMap<String, CachedResponse> variants = storage.get(key);
        if (variants == null) {
            return;
        }

        variants.remove(response.getVariantKey(), response);
        removeFromAccessOrder(key, response.getVariantKey());
        if (variants.isEmpty()) {
            storage.remove(key, variants);
        }
    }

    public synchronized void clear() {
        storage.clear();

        synchronized (accessOrder) {
            accessOrder.clear();
        }
    }

    private boolean isExpired(CachedResponse response) {
        return System.currentTimeMillis() - response.getCachedAt() >= ttl;
    }

    private void removeFromAccessOrder(String key, String variantKey) {
        synchronized (accessOrder) {
            accessOrder.remove(key + ":" + variantKey);
        }
    }

    private void evictIfNeeded()  {
        while (accessOrder.size() > maxEntries) {
            Map.Entry<String, CachedResponse> oldestCachedResponse;
            synchronized (accessOrder) {
                oldestCachedResponse = accessOrder.entrySet().iterator().next();
                accessOrder.remove(oldestCachedResponse.getKey());
            }
            CachedResponse responseToRemove = oldestCachedResponse.getValue();
            evictions.incrementAndGet();
            for(Map.Entry<String, ConcurrentHashMap<String, CachedResponse>> cacheEntry : storage.entrySet()){
                ConcurrentHashMap<String, CachedResponse> variants = cacheEntry.getValue();
                for (Map.Entry<String, CachedResponse> variant : variants.entrySet()){
                    if (variant.getValue() == responseToRemove){
                        variants.remove(variant.getKey(), responseToRemove);
                    }
                }
                if (variants.isEmpty()){
                    storage.remove(cacheEntry.getKey(), variants);
                }
            }
        }
    }

    public void resetStats() {
        hits.set(0);
        misses.set(0);
        evictions.set(0);
    }


}
