package sk.demo.ui.core;

import com.microsoft.playwright.*;
import com.microsoft.playwright.assertions.PlaywrightAssertions;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import sk.demo.ui.config.Config;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Test fixtures:
 *  - one Playwright + Browser per test class (PER_CLASS lifecycle -> safe for parallel classes, Playwright is not thread-safe)
 *  - a fresh, isolated BrowserContext + Page per test
 *  - extra contexts for a second actor/app via {@link #newActor(Path)} (e.g. back-office admin)
 *  - tracing + video recorded for every context, kept only when the test fails (configurable)
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ExtendWith(FailureWatcher.class)
public abstract class BaseTest {
    protected Playwright playwright;
    protected Browser browser;
    protected BrowserContext context;
    protected Page page;
    protected ScenarioContext scenario;

    private final List<BrowserContext> contexts = new ArrayList<>();
    private Path videoTmp;

    @BeforeAll
    void launchBrowser() {
        writeAllureEnvironment();
        playwright = Playwright.create();
        PlaywrightAssertions.setDefaultAssertionTimeout(Config.getInt("timeout.assertion.ms"));
        BrowserType type = switch (Config.get("browser")) {
            case "firefox" -> playwright.firefox();
            case "webkit" -> playwright.webkit();
            default -> playwright.chromium();
        };
        browser = type.launch(new BrowserType.LaunchOptions()
                .setHeadless(Config.getBool("headless"))
                .setSlowMo(Config.getInt("slowmo.ms")));
    }

    /** Environment widget in Allure: shows which OFBiz the run actually used. */
    private static synchronized void writeAllureEnvironment() {
        try {
            Path dir = Paths.get(System.getProperty("allure.results.directory", "target/allure-results"));
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("environment.properties"), String.join("\n",
                    "OFBiz=" + Config.ofbizUrl(),
                    "PetClinic=" + Config.petclinicUrl(),
                    "Desktop.JDBC=" + Config.get("desktop.jdbc.url"),
                    "Browser=" + Config.get("browser"),
                    "Java=" + System.getProperty("java.version"),
                    "OS=" + System.getProperty("os.name")) + "\n");
        } catch (IOException e) {
            System.err.println("Cannot write Allure environment: " + e.getMessage());
        }
    }

    @AfterAll
    void closeBrowser() {
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }

    @BeforeEach
    void openContext() throws IOException {
        scenario = new ScenarioContext();
        videoTmp = Files.createTempDirectory("pw-video");
        context = newContext(null);
        page = context.newPage();
    }

    /** Second user / second app in the same test, isolated cookies. Optional storageState = reuse a login. */
    protected Page newActor(Path storageState) {
        Page p = newContext(storageState).newPage();
        if (Demo.enabled()) p.bringToFront(); // headed demo: show the window of the actor that acts now
        return p;
    }

    private BrowserContext newContext(Path storageState) {
        Browser.NewContextOptions o = new Browser.NewContextOptions()
                .setViewportSize(Config.getInt("viewport.width"), Config.getInt("viewport.height"))
                .setLocale("en-US")
                .setIgnoreHTTPSErrors(Config.getBool("ignore.https.errors"));
        if (!"never".equals(Config.get("artifacts.video"))) {
            o.setRecordVideoDir(videoTmp).setRecordVideoSize(1280, 870);
        }
        if (storageState != null) o.setStorageStatePath(storageState);
        if (Demo.enabled()) o.setViewportSize((com.microsoft.playwright.options.ViewportSize) null); // headed demo: the page fills the real window (placed by record-demo.sh)
        BrowserContext ctx = browser.newContext(o);
        if (Demo.enabled()) Demo.install(ctx);
        ctx.setDefaultTimeout(Config.getInt("timeout.action.ms"));
        ctx.setDefaultNavigationTimeout(Config.getInt("timeout.navigation.ms"));
        if (!"never".equals(Config.get("artifacts.trace"))) {
            ctx.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true).setSources(true));
        }
        contexts.add(ctx);
        return ctx;
    }

    /** Called by {@link FailureWatcher} right after the test body. */
    void finishTest(boolean failed, String testName) {
        String safe = (getClass().getSimpleName() + "_" + testName).replaceAll("[^A-Za-z0-9._-]", "_");
        Path outDir = Paths.get(Config.get("artifacts.dir"), safe);
        try {
            onTestFinished(failed, outDir);
        } catch (RuntimeException e) {
            System.err.println("onTestFinished failed: " + e.getMessage());
        }
        boolean keepTrace = keep(Config.get("artifacts.trace"), failed);
        boolean keepVideo = keep(Config.get("artifacts.video"), failed);
        int i = 0;
        for (BrowserContext ctx : contexts) {
            i++;
            String actor = "actor" + i;
            try {
                if (failed) {
                    for (Page p : ctx.pages()) {
                        Path png = outDir.resolve(actor + "-failure.png");
                        p.screenshot(new Page.ScreenshotOptions().setPath(png).setFullPage(true));
                        Artifacts.attach(actor + " screenshot (" + p.url() + ")", "image/png", "png", png);
                    }
                }
                if (!"never".equals(Config.get("artifacts.trace"))) {
                    if (keepTrace) {
                        Path zip = outDir.resolve(actor + "-trace.zip");
                        ctx.tracing().stop(new Tracing.StopOptions().setPath(zip));
                        Artifacts.attach(actor + " Playwright trace (open in trace.playwright.dev)", "application/zip", "zip", zip);
                    } else {
                        ctx.tracing().stop();
                    }
                }
                List<Video> videos = ctx.pages().stream().map(Page::video).filter(v -> v != null).toList();
                ctx.close();
                for (Video v : videos) {
                    if (keepVideo) {
                        Path webm = outDir.resolve(actor + "-video.webm");
                        v.saveAs(webm);
                        Artifacts.attach(actor + " video", "video/webm", "webm", webm);
                    }
                    v.delete();
                }
            } catch (PlaywrightException e) {
                System.err.println("Artifact handling failed for " + actor + ": " + e.getMessage());
            }
        }
        contexts.clear();
    }

    /**
     * Hook for subclasses that drive something besides the browser (e.g. the desktop app):
     * runs right after the test body, before browser contexts are closed. Failure artifacts go to outDir.
     */
    protected void onTestFinished(boolean failed, Path outDir) {
    }

    private static boolean keep(String mode, boolean failed) {
        return "always".equals(mode) || ("on-failure".equals(mode) && failed);
    }
}
