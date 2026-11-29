package com.cache.proxy.server;

import com.cache.proxy.cache.Cache;
import com.cache.proxy.client.OriginClient;
import com.cache.proxy.config.ProxyConfig;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;

public class ProxyServer {

    private final HttpServer server;
    private final Cache cache;
    private final HttpServer managementServer;

    public ProxyServer(ProxyConfig config) throws IOException {
        cache = new Cache(60_000, config.getMaxEntries());
        server = HttpServer.create(new InetSocketAddress(config.getPort()), 0);
        OriginClient originClient = new OriginClient(config);
        server.createContext("/", new RequestHandler(originClient, cache));
        managementServer = HttpServer.create(new InetSocketAddress(8081), 0);
        managementServer.createContext("/cache", new CacheManagementHandler(cache));
    }

    public void printCacheStats() {
        System.out.println("Cache Statistics:");
        System.out.println("Hits: " + cache.getHits());
        System.out.println("Misses: " + cache.getMisses());
        System.out.println("Evictions: " + cache.getEvictions());
    }

    public void StartServer() {
        server.start();
        managementServer.start();

        Runtime runtime = Runtime.getRuntime();
        System.out.println("[INFO] Starting Caching Proxy...");
        System.out.println("[INFO] Java: " + System.getProperty("java.version"));
        System.out.println("[INFO] JVM: " + System.getProperty("java.vm.name"));
        System.out.println("[INFO] OS: " + System.getProperty("os.name"));
        System.out.println("[INFO] OS Version: " + System.getProperty("os.version"));
        System.out.println("[INFO] Architecture: " + System.getProperty("os.arch"));
        System.out.println("[INFO] CPUs: " + runtime.availableProcessors());
        System.out.println("[INFO] JVM Max Memory: " +
                runtime.maxMemory() / (1024 * 1024) + " MB");
        System.out.println("[INFO] JVM Allocated Memory: " +
                runtime.totalMemory() / (1024 * 1024) + " MB");

        System.out.println("[INFO] Server: Java HttpServer");
        System.out.println("[INFO] Address: " +
                server.getAddress().getHostString() + ":" +
                server.getAddress().getPort());

        System.out.println("[INFO] Proxy is ready to accept requests");
    }
}
