package com.cache.proxy;

import com.cache.proxy.config.ProxyConfig;
import com.cache.proxy.server.ProxyServer;
import java.io.IOException;

public class Main {

    public static void main(String[] args) throws IOException, InterruptedException {
        ProxyConfig config = new ProxyConfig(8080, "https://dummyjson.com");
        ProxyServer server = new ProxyServer(config);
        server.StartServer();
    }
}
