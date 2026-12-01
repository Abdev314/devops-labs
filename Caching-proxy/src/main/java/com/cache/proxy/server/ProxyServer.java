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

    private static void logStartup(String message) throws InterruptedException {
        ServerLogger.info(message);
        Thread.sleep(600);
    }

    public void StartServer() throws InterruptedException {
        server.start();
        managementServer.start();

        Runtime runtime = Runtime.getRuntime();
        logStartup("Starting Caching Proxy...");
        logStartup("Java: " + System.getProperty("java.version"));
        logStartup("JVM: " + System.getProperty("java.vm.name"));
        logStartup("Operating System: " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
        logStartup("Architecture: " + System.getProperty("os.arch"));
        logStartup("Available Processors: " + runtime.availableProcessors());
        logStartup("JVM Maximum Memory: " + runtime.maxMemory() / (1024 * 1024) + " MB");
        logStartup("JVM Allocated Memory: " + runtime.totalMemory() / (1024 * 1024) + " MB");
        logStartup("HTTP Engine: Java HttpServer");
        logStartup("Listening on: " + server.getAddress().getHostString() + ":" + server.getAddress().getPort());
        logStartup("Caching Proxy is ready to accept requests");
    }
}
