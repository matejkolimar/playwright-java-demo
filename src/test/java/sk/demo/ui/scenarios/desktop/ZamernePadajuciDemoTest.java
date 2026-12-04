package sk.demo.ui.scenarios.desktop;

import com.microsoft.playwright.Page;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.pages.ofbiz.backoffice.AdminSession;
import sk.demo.ui.steps.BackOfficeSteps;
import sk.demo.ui.steps.ModuleSteps;
import sk.demo.ui.steps.ShopSteps;

import java.time.LocalDate;

/**
 * FAILS ON PURPOSE. After approval the test expects a delivery date in the back-office that nobody has set
 * (the date appears only after the planning module schedules the delivery). It is used in the demo recording to show
 * what a failure looks like in the Allure report (screenshots, Playwright trace, video, desktop window).
 * Excluded from normal runs, see pom.xml (excludedGroups):
 *   ./mvnw test -Dgroups=zamerne-padajuci -DexcludedGroups=none -Dretries=0
 */
@Epic("Desktop (Forms stand-in)")
@Feature("Ukážka pádu")
@Tag("zamerne-padajuci")
class ZamernePadajuciDemoTest extends DesktopBase {

    @Test
    @DisplayName("Zámerne padajúci test (demo) – DSK-04 back-office čaká dátum doručenia ešte pred naplánovaním")
    void deliveryDateExpectedTooEarly() {
        LocalDate required = LocalDate.now().plusDays(5);
        new ShopSteps(page, scenario)
                .loginAsDemoCustomer()
                .addProductToCart("round-gizmo-GZ-2644-p", "GZ-2644")
                .checkoutWithOfflinePayment();
        desktopSteps
                .openOrdersForm()
                .findOrderFromShop("Demo Customer", "GZ-2644")
                .releaseLineToLogistics("Web Store", required, "Severný");
        new ModuleSteps(newActor(null), scenario).addCertificationRecord("ISCC EU", "EU-ISCC-FAIL-" + (System.currentTimeMillis() % 100000), "SK021 Trnavský kraj");
        desktopSteps.approve();

        Page backOffice = newActor(AdminSession.storageState(browser));
        try {
            new BackOfficeSteps(backOffice, scenario).verifyApprovedWithDeliveryDate(required); // nobody set this date yet
        } catch (AssertionError e) {
            throw new AssertionError("ZÁMERNE PADAJÚCI TEST (demo), nie je to chyba aplikácie. Ukazuje, čo report zachytí pri páde "
                    + "(screenshot prehliadača aj desktop appky, Playwright trace a video). Back-office ešte nemá dátum doručenia, "
                    + "lebo dodávku nikto nenaplánoval. Pôvodná chyba: " + e.getMessage(), e);
        }
    }
}
