package sk.demo.ui.core;

import com.microsoft.playwright.BrowserContext;
import sk.demo.ui.config.Config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * "Demo mode" for screen recordings (scripts/record-demo.sh): the browser is headed with a real window size,
 * a fake cursor + click ripple + element outline are injected into every page, a step panel is shown
 * and every Allure step ends with a short pause so a viewer can follow. Off by default, tests behave the same.
 */
public final class Demo {
    private static String overlayScript;

    private Demo() {}

    private static final java.util.Map<String, Runnable> FRONT = new java.util.concurrent.ConcurrentHashMap<>();

    /** Step classes register how to raise "their" window; steps are matched by the first word of their name ("Desktop: ...", "E-shop: ..."). */
    public static void registerFront(String firstWord, Runnable raise) {
        FRONT.put(firstWord, raise);
    }

    /** Called when a top-level step starts: raises the browser page / desktop window the step is about to use. */
    public static void front(String stepName) {
        if (!enabled() || stepName == null) return;
        String key = stepName.split("[ :]", 2)[0];
        Runnable r = FRONT.get(key);
        if (r != null) {
            try {
                r.run();
            } catch (RuntimeException e) {
                System.err.println("Cannot raise window for '" + key + "': " + e.getMessage());
            }
        }
    }

    /**
     * Asks the window manager to raise a window by (part of) its title. Needed on Xvfb + xfwm4, where a plain
     * Window.toFront() from Java is often ignored. No-op without wmctrl or without a display.
     */
    public static void raiseByTitle(String titlePart) {
        if (!enabled()) return;
        try {
            Process p = new ProcessBuilder("wmctrl", "-a", titlePart).redirectErrorStream(true).start();
            p.getInputStream().readAllBytes();
            p.waitFor(3, java.util.concurrent.TimeUnit.SECONDS);
        } catch (IOException e) {
            // wmctrl not installed: fine, the windows are then raised the Java way only
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Same as Allure.step, but raises the window of the app the step is about to use (needs no listener, works in every thread). */
    public static void step(String name, io.qameta.allure.Allure.ThrowableRunnableVoid body) {
        io.qameta.allure.Allure.step(name, () -> {
            sk.demo.ui.demo.DemoStepPanel.announce(name);
            front(name);
            body.run();
        });
    }

    public static boolean enabled() {
        return Config.find("demo.mode") != null && Config.getBool("demo.mode");
    }

    public static void pauseAfterStep() {
        if (!enabled()) return;
        String ms = Config.find("demo.pause.ms");
        sleep(ms == null ? 0 : Integer.parseInt(ms));
    }

    /** Fake cursor, ripple and outline. Playwright moves the mouse with synthetic events, nothing is drawn by itself. */
    static void install(BrowserContext ctx) {
        ctx.addInitScript(overlay());
    }

    private static synchronized String overlay() {
        if (overlayScript == null) {
            try (InputStream in = Demo.class.getClassLoader().getResourceAsStream("demo-overlay.js")) {
                overlayScript = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException | NullPointerException e) {
                throw new IllegalStateException("demo-overlay.js not found", e);
            }
        }
        return overlayScript;
    }

    public static void sleep(long ms) {
        if (ms <= 0) return;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
