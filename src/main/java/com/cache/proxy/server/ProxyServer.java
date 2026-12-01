package com.cache.proxy.server;

import com.cache.proxy.cache.Cache;
import com.cache.proxy.client.OriginClient;
import com.cache.proxy.config.ProxyConfig;
import com.cache.proxy.logging.ServerLogger;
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

    public void StartServer() {
        server.start();
        managementServer.start();

        Runtime runtime = Runtime.getRuntime();
        ServerLogger.info("Starting Caching Proxy...");
        ServerLogger.info("Java: " + System.getProperty("java.version"));
        ServerLogger.info("JVM: " + System.getProperty("java.vm.name"));
        ServerLogger.info("Operating System: " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
        ServerLogger.info("Architecture: " + System.getProperty("os.arch"));
        ServerLogger.info("Available Processors: " + runtime.availableProcessors());
        ServerLogger.info("JVM Maximum Memory: " + runtime.maxMemory() / (1024 * 1024) + " MB");
        ServerLogger.info("JVM Allocated Memory: " + runtime.totalMemory() / (1024 * 1024) + " MB");
        ServerLogger.info("HTTP Engine: Java HttpServer");
        ServerLogger.info("Listening on: " + server.getAddress().getHostString() + ":" + server.getAddress().getPort());
        ServerLogger.info("Caching Proxy is ready to accept requests.");
    }
}
