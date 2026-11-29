package com.cache.proxy;

import com.cache.proxy.cli.Command;
import com.cache.proxy.cli.CommandParser;
import com.cache.proxy.config.ProxyConfig;
import com.cache.proxy.server.ProxyServer;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class Main {

    public static void main(String[] args) throws IOException, InterruptedException {
        CommandParser parser = new CommandParser();
        parser.parse(args);
        if (parser.getCommand() == Command.CacheStats) {
            HttpClient client = HttpClient.newHttpClient();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8081/cache/stats"))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request, HttpResponse.BodyHandlers.ofString()
            );

            System.out.println(response.body());
            return;
        }

        if (parser.getCommand() == Command.ClearCache) {
            HttpClient client = HttpClient.newHttpClient();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8081/cache/clear"))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = client.send(
                    request, HttpResponse.BodyHandlers.ofString()
            );

            System.out.println(response.body());
            return;
        }

        ProxyConfig config = new ProxyConfig(
                parser.getPort() == 0 ? 8080 : parser.getPort(),
                parser.getOrigin() == null ? "https://dummyjson.com" : parser.getOrigin(),
                parser.getMaxEntries()
        );

        ProxyServer server = new ProxyServer(config);
        server.StartServer();
    }
}

