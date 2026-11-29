package com.cache.proxy.cli;

public class CommandParser {

    private int port;
    private String origin;
    private Command command;
    private int maxEntries = 100;

    public CommandParser() {}

    public int getPort() { return port; }
    public String getOrigin() { return origin; }
    public Command getCommand() { return command; }
    public int getMaxEntries() { return maxEntries; }

    public void parse(String[] args) {

        for (int i = 0; i < args.length; i++) {

            if (args[i].equals("--port")) {
                port = Integer.parseInt(args[++i]);
                command = Command.StartProxy;
            }

            if (args[i].equals("--origin")) {
                origin = args[++i];
                command = Command.StartProxy;
            }

            if (args[i].equals("--clear-cache")) {
                command = Command.ClearCache;
            }

            if (args[i].equals("--max-entries")) {
                maxEntries = Integer.parseInt(args[++i]);
                command = Command.StartProxy;
            }

            if (args[i].equals("--cache-stats")) {
                command = Command.CacheStats;
            }
        }
    }
}