package sk.demo.ui.scenarios.desktop;

import io.qameta.allure.Allure;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import sk.demo.ui.config.Config;
import sk.demo.ui.core.BaseTest;
import sk.demo.ui.core.ModulesServer;
import sk.demo.ui.desktop.FormsDriver;
import sk.demo.ui.steps.DesktopSteps;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Base for scenarios that use the browser AND the Forms-like desktop application AND the small web modules.
 * They all work on the database of the LOCAL OFBiz (scripts/start-ofbiz.sh). The desktop app needs a display:
 * on Linux without one run Maven under xvfb-run. When something is missing the tests are skipped, not failed.
 */
abstract class DesktopBase extends BaseTest {
    protected FormsDriver desktop;
    protected DesktopSteps desktopSteps;

    @BeforeEach
    void launchDesktop(TestInfo info) {
        assumeTrue(!GraphicsEnvironment.isHeadless(),
                "No display for the desktop app (on Linux: xvfb-run -a ./mvnw test)");
        assumeTrue(Config.ofbizIsLocal(), "Desktop app and modules need the local OFBiz DB (ofbiz.env=local)");
        URI db = URI.create(Config.get("desktop.jdbc.url").replace("jdbc:", ""));
        assumeTrue(reachable(db.getHost(), db.getPort()),
                "OFBiz Derby network server not reachable on " + db.getHost() + ":" + db.getPort() + " (scripts/start-ofbiz.sh)");
        ModulesServer.ensureRunning();
        desktop = FormsDriver.launch();
        desktopSteps = new DesktopSteps(desktop, scenario,
                getClass().getSimpleName() + "_" + info.getTestMethod().orElseThrow().getName());
    }

    @Override
    protected void onTestFinished(boolean failed, Path outDir) {
        if (failed && desktop != null) {
            Path png = desktop.screenshot(outDir.resolve("desktop-failure.png"));
            try (InputStream in = Files.newInputStream(png)) {
                Allure.addAttachment("desktop screenshot (failure)", "image/png", in, "png");
            } catch (IOException e) {
                System.err.println("Cannot attach desktop screenshot: " + e.getMessage());
            }
        }
    }

    @AfterEach
    void closeDesktop() {
        if (desktop != null) desktop.close();
        desktop = null;
    }

    private static boolean reachable(String host, int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** First day from {@code from} on that has no slots yet, so repeated runs on the same database start with an empty schedule. */
    protected java.time.LocalDate firstDayWithoutSlots(java.time.LocalDate from) {
        sk.demo.shared.Db db = sk.demo.shared.Db.fromSettings();
        java.time.LocalDate day = from;
        while (db.query("SELECT COUNT(*) FROM XXD_SLOT WHERE SLOT_DATE = ?", rs -> rs.getInt(1), day).get(0) > 0) day = day.plusDays(1);
        return day;
    }
}
