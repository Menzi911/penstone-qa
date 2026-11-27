package com.penstone.qa.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Locale;
import java.util.Properties;

/**
 * Framework settings. Each value is resolved in this order:
 * <ol>
 *   <li>a JVM system property ({@code -Dbrowser=firefox})</li>
 *   <li>an environment variable with the key in upper snake case ({@code BROWSER=firefox}, {@code BASE_URL=...})</li>
 *   <li>{@code config.properties} on the classpath</li>
 * </ol>
 * TestNG suite parameters ({@code <parameter name="browser" value="edge"/>}) are applied on top of this by
 * {@code BaseTest}, so one suite can run several browsers or viewports.
 */
public final class Config {

    private static final String FILE = "config.properties";
    private static final Properties FILE_PROPS = load();

    private Config() {
    }

    public static String baseUrl() {
        String url = get("baseUrl");
        return url.endsWith("/") ? url : url + "/";
    }

    public static String browser() {
        return get("browser").toLowerCase(Locale.ROOT);
    }

    public static boolean headless() {
        return Boolean.parseBoolean(get("headless"));
    }

    /** Explicit-wait timeout. */
    public static Duration timeout() {
        return Duration.ofSeconds(Long.parseLong(get("timeout")));
    }

    public static Duration pageLoadTimeout() {
        return Duration.ofSeconds(Long.parseLong(get("pageLoadTimeout")));
    }

    /** {@code desktop}, {@code mobile} or {@code <width>x<height>}. */
    public static String viewport() {
        return get("viewport");
    }

    /** Run browsers with prefers-reduced-motion: reduce, which makes the site's scrolling instant. */
    public static boolean reducedMotion() {
        return Boolean.parseBoolean(get("reducedMotion"));
    }

    /** Retries per failed test (0 turns retries off). Capped at 1 by the brief. */
    public static int retryCount() {
        return Math.max(0, Math.min(1, Integer.parseInt(get("retryCount"))));
    }

    /**
     * Live guard. Tests in the {@code submits-data} and {@code chat-live} groups skip unless this is true.
     * While it is false, Chrome and Edge also block requests to the paid chat API.
     */
    public static boolean allowLive() {
        return Boolean.parseBoolean(get("allowLive"));
    }

    public static String get(String key) {
        String value = System.getProperty(key);
        if (isBlank(value)) {
            value = System.getenv(toEnvName(key));
        }
        if (isBlank(value)) {
            value = FILE_PROPS.getProperty(key);
        }
        if (isBlank(value)) {
            throw new IllegalStateException("Missing setting '" + key + "' (system property, env var "
                    + toEnvName(key) + " or " + FILE + ")");
        }
        return value.trim();
    }

    static String toEnvName(String key) {
        return key.replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase(Locale.ROOT);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static Properties load() {
        Properties props = new Properties();
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) {
                throw new IllegalStateException(FILE + " not found on the classpath");
            }
            props.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return props;
    }
}
