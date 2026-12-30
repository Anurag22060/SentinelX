package com.sentinelx.automation.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** Resolution order: system property, environment variable, repository .env, config.properties. */
public final class Config {
    private static final Properties DEFAULTS = new Properties();
    private static final Map<String, String> DOTENV = new HashMap<>();

    static {
        try (InputStream in = Config.class.getResourceAsStream("/config/config.properties")) {
            DEFAULTS.load(in);
            for (Path candidate : new Path[]{Path.of(".env"), Path.of("..", ".env")}) {
                if (Files.exists(candidate)) {
                    Files.readAllLines(candidate).stream()
                            .filter(l -> !l.startsWith("#") && l.contains("="))
                            .forEach(l -> DOTENV.put(l.substring(0, l.indexOf('=')).trim(),
                                    l.substring(l.indexOf('=') + 1).trim()));
                    break;
                }
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Config() {
    }

    public static String get(String key) {
        String env = key.toUpperCase().replace('.', '_');
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) value = System.getenv(env);
        if (value == null || value.isBlank()) value = DOTENV.get(env);
        if (value == null || value.isBlank()) value = DEFAULTS.getProperty(key);
        return value == null ? "" : value;
    }

    public static String required(String key) {
        String value = get(key);
        if (value.isBlank()) {
            throw new IllegalStateException("Missing configuration: set " + key.toUpperCase().replace('.', '_'));
        }
        return value;
    }

    public static String baseUrl() { return get("base.url"); }
    public static String apiUrl() { return get("api.url"); }
    public static String seedPassword() { return required("sentinelx.seed.password"); }
    public static String jwtSecret() { return required("jwt.secret"); }
    public static boolean headless() { return Boolean.parseBoolean(get("headless")); }
    public static Duration timeout() { return Duration.ofSeconds(Long.parseLong(get("timeout.seconds"))); }
    public static int retryCount() { return Integer.parseInt(get("retry.count")); }
}
