package com.cache.proxy.cli;

public class CommandParser {

    private String port;
    private String origin;
    private Command command;

    public CommandParser() {}

    public String getPort() { return port; }
    public String getOrigin() { return origin; }
    public Command getCommand() { return command; }

    public void parse(String[] args) {

        for (int i = 0; i < args.length; i++) {

            if (args[i].equals("--port")) {
                port = args[++i];
                command = Command.StartProxy;
            }

            if (args[i].equals("--origin")) {
                origin = args[++i];
                command = Command.StartProxy;
            }

            if (args[i].equals("--clear-cache")) {
                command = Command.ClearCache;
            }
        }
    }
}