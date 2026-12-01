package com.cache.proxy.logging;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class ServerLogger {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private ServerLogger() {}

    private static void log(String level, String message) {
        String timestamp = LocalTime.now().format(TIME_FORMAT);
        System.out.printf("[%s %s] %s%n", timestamp, level, message);
    }

    public static void info(String message) { log("INFO", message); }
    public static void warn(String message) { log("WARN", message); }
    public static void error(String message) { log("ERROR", message); }
}
