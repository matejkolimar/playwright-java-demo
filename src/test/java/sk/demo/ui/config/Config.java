package sk.demo.ui.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Central config. Lookup order: system property > environment variable > config.local.properties > config.properties.
 * Env var name = key upper-cased with dots replaced by underscores (ofbiz.admin.password -> OFBIZ_ADMIN_PASSWORD).
 */
public final class Config {
    private static final Properties FILE = new Properties();

    static {
        load("config.properties");
        load("config.local.properties"); // optional, git-ignored
    }

    private Config() {}

    private static void load(String name) {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(name)) {
            if (in != null) FILE.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + name, e);
        }
    }

    public static String get(String key) {
        String v = find(key);
        if (v == null) throw new IllegalStateException("Missing config key: " + key);
        return v;
    }

    /** Like {@link #get} but returns null for missing or empty values. */
    public static String find(String key) {
        String sys = System.getProperty(key);
        if (sys != null && !sys.isBlank()) return sys;
        String env = System.getenv(key.toUpperCase().replace('.', '_'));
        if (env != null && !env.isBlank()) return env;
        String file = FILE.getProperty(key);
        return file == null || file.isBlank() ? null : file.trim();
    }

    public static int getInt(String key) { return Integer.parseInt(get(key)); }
    public static boolean getBool(String key) { return Boolean.parseBoolean(get(key)); }

    // typed shortcuts
    /** ofbiz.base.url if set, otherwise ofbiz.url.local / ofbiz.url.public by ofbiz.env. */
    public static String ofbizUrl() {
        String explicit = find("ofbiz.base.url");
        if (explicit != null) return explicit.replaceAll("/+$", "");
        return get("ofbiz.url." + get("ofbiz.env"));
    }

    public static boolean ofbizIsLocal() {
        String host = java.net.URI.create(ofbizUrl()).getHost();
        return "localhost".equals(host) || "127.0.0.1".equals(host);
    }
    public static String modulesUrl() { return get("modules.url").replaceAll("/+$", ""); }
    public static String petclinicUrl() { return get("petclinic.url"); }
}
