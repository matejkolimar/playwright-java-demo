package sk.demo.ui.demo;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;

import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * Screen-recording helper: opens a generated Allure report in a visible browser and walks through it
 * (overview, behaviors, one test with its steps and a screenshot attachment).
 * Usage: exec:java -Dexec.mainClass=sk.demo.ui.demo.ReportTour -Dexec.args="<index.html> <ok|failure>"
 */
public class ReportTour {
    public static void main(String[] args) {
        Path report = Path.of(args[0]).toAbsolutePath();
        boolean failure = args.length > 1 && args[1].equals("failure");
        try (Playwright pw = Playwright.create()) {
            Browser browser = pw.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false).setSlowMo(500));
            BrowserContext ctx = browser.newContext(new Browser.NewContextOptions().setViewportSize((com.microsoft.playwright.options.ViewportSize) null));
            Page p = ctx.newPage();
            p.setDefaultTimeout(15000);
            p.navigate(report.toUri().toString());
            pause(p, 4500); // overview: 100 % or the failed share

            p.getByText("Behaviors", new Page.GetByTextOptions().setExact(true)).click();
            pause(p, 1500);
            p.getByText("Desktop (Forms stand-in)", new Page.GetByTextOptions().setExact(true)).first().click();
            p.getByText(failure ? "Ukážka pádu" : "Od objednávky po naplánovanú dodávku", new Page.GetByTextOptions().setExact(true)).first().click();
            p.getByText(failure ? "Zámerne padajúci test" : "DSK-01").first().click();
            pause(p, 2500);

            if (failure) {
                // failure message first, then the attachments (screenshot, trace, video, desktop window)
                pause(p, 3000);
                for (String att : new String[]{"desktop screenshot (failure)", "actor3 screenshot", "actor3 video"}) {
                    Locator l = p.getByText(att).first();
                    if (l.count() > 0) {
                        l.scrollIntoViewIfNeeded();
                        l.click();
                        pause(p, 3500);
                    }
                }
                p.mouse().wheel(0, 600);
                pause(p, 3500);
            } else {
                p.getByText(Pattern.compile("Desktop: sklad \\(LOV\\)")).first().click();
                pause(p, 1500);
                p.getByText("desktop - uložené").first().click();
                pause(p, 5000);
            }
            browser.close();
        }
    }

    private static void pause(Page p, int ms) {
        p.waitForTimeout(ms);
    }
}
