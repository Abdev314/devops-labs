package com.cache.proxy.config;

public class ProxyConfig {

    private final int port;
    private final String origin;

    public ProxyConfig(int port, String origin) {
        this.port = port;
        this.origin = origin;
    }

    public int getPort() { return port; }
    public String getOrigin() { return origin; }
}