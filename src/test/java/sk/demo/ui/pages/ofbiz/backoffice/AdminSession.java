package sk.demo.ui.pages.ofbiz.backoffice;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import sk.demo.ui.config.Config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Logs the admin into the back-office apps once and saves cookies (storageState) to a file.
 * Tests then open a context with that state and skip the login screen.
 * The file is re-created when older than 15 minutes (server-side session timeout).
 */
public final class AdminSession {
    private static final String[] APPS = {"ordermgr", "partymgr"};
    private static final Duration MAX_AGE = Duration.ofMinutes(15);

    private AdminSession() {}

    public static synchronized Path storageState(Browser browser) {
        String host = java.net.URI.create(Config.ofbizUrl()).getHost();
        Path file = Paths.get(Config.get("auth.dir"), "ofbiz-admin-" + host + ".json"); // one file per environment
        try {
            if (Files.exists(file)) {
                FileTime t = Files.getLastModifiedTime(file);
                if (t.toInstant().isAfter(Instant.now().minus(MAX_AGE))) return file;
            }
            Files.createDirectories(file.getParent());
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        try (BrowserContext ctx = browser.newContext(new Browser.NewContextOptions()
                .setIgnoreHTTPSErrors(Config.getBool("ignore.https.errors")))) {
            ctx.setDefaultNavigationTimeout(Config.getInt("timeout.navigation.ms"));
            Page p = ctx.newPage();
            for (String app : APPS) {
                BackOfficeLoginPage login = new BackOfficeLoginPage(p).open(app);
                login.loginAs(Config.get("ofbiz.admin.user"), Config.get("ofbiz.admin.password"));
                assertThat(login.logoutLink()).isAttached();
            }
            ctx.storageState(new BrowserContext.StorageStateOptions().setPath(file));
        }
        return file;
    }
}
