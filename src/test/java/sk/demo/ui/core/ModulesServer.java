package sk.demo.ui.core;

import sk.demo.modules.ModulesApp;
import sk.demo.shared.Db;
import sk.demo.ui.config.Config;

import java.io.IOException;
import java.net.URI;

/** Starts the demo web modules inside the test JVM once (or uses an already running instance on the same port). */
public final class ModulesServer {
    private static boolean started;

    private ModulesServer() {}

    public static synchronized void ensureRunning() {
        if (started) return;
        URI u = URI.create(Config.modulesUrl());
        try (java.net.Socket s = new java.net.Socket()) {
            s.connect(new java.net.InetSocketAddress(u.getHost(), u.getPort()), 500);
            started = true; // somebody else already runs it (e.g. started by hand)
            return;
        } catch (IOException notRunning) {
            // fall through and start it
        }
        try {
            ModulesApp.start(u.getPort(), new Db(Config.get("desktop.jdbc.url"), Config.get("desktop.jdbc.user"), Config.get("desktop.jdbc.password")));
            started = true;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot start the demo modules on " + u, e);
        }
    }
}
