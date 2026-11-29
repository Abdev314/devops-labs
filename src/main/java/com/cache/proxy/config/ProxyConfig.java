package com.cache.proxy.config;

public class ProxyConfig {

    private final int port;
    private final String origin;
    private final int maxEntries;


    public ProxyConfig(int port, String origin, int maxEntries) {
        this.port = port;
        this.origin = origin;
        this.maxEntries = maxEntries;
    }

    public int getPort() { return port; }
    public String getOrigin() { return origin; }
    public int getMaxEntries() { return  maxEntries; }
}