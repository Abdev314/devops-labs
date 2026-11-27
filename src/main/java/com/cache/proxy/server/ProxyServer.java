package com.cache.proxy.server;

import com.cache.proxy.config.ProxyConfig;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;

public class ProxyServer {

    private HttpServer server;

    public ProxyServer(ProxyConfig config) throws IOException {
        server = HttpServer.create(new InetSocketAddress(config.getPort()), 0);
        server.createContext("/", new RequestHandler());
    }
    public void StartServer(){
        server.start();
        System.out.println("Java server is running !");
    }


}
