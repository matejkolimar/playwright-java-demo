package sk.demo.ui.scenarios.desktop;

import com.microsoft.playwright.Page;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.steps.ModuleSteps;
import sk.demo.ui.steps.ShopSteps;

import java.time.LocalDate;

@Epic("Desktop (Forms stand-in)")
@Feature("Pravidlá medzi systémami")
@Tag("desktop") @Tag("cross-app") @Tag("negative")
class ApprovalRuleCrossAppTest extends DesktopBase {

    @Test
    @DisplayName("DSK-03 Schválenie je zamietnuté, kým riadok nemá záznam o certifikácii z webového modulu")
    void approvalNeedsCertificationRecord() {
        new ShopSteps(page, scenario)
                .loginAsDemoCustomer()
                .addProductToCart("round-gizmo-GZ-2644-p", "GZ-2644")
                .checkoutWithOfflinePayment();

        desktopSteps
                .openOrdersForm()
                .findOrderFromShop("Demo Customer", "GZ-2644")
                .releaseLineToLogistics("Web Store", LocalDate.now().plusDays(4), "Rýchla")
                .approveIsRefusedWithoutCertificate();

        Page modules = newActor(null);
        new ModuleSteps(modules, scenario).addCertificationRecord("REDcert", "RC-DEMO-" + (System.currentTimeMillis() % 100000), "SK010 Bratislavský kraj");

        desktopSteps.approve();
    }
}
