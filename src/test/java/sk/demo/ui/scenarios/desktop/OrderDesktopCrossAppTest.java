package sk.demo.ui.scenarios.desktop;

import com.microsoft.playwright.Page;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.pages.ofbiz.backoffice.AdminSession;
import sk.demo.ui.steps.BackOfficeSteps;
import sk.demo.ui.steps.ShopSteps;

import java.time.LocalDate;

@Epic("Desktop (Forms stand-in)")
@Feature("Dispečing objednávok")
@Tag("desktop") @Tag("cross-app")
class OrderDesktopCrossAppTest extends DesktopBase {

    @Test
    @DisplayName("DSK-01 Objednávka z e-shopu, dispečing v desktope, kontrola v back-office")
    void orderFromShopIsDispatchedInDesktopAndVisibleInBackOffice() {
        LocalDate deliveryDate = LocalDate.now().plusDays(3);
        String note = "Doručiť do skladu Žilina, volať pred príchodom (" + System.currentTimeMillis() + ")";

        // 1. web: customer orders in the e-shop
        new ShopSteps(page, scenario)
                .loginAsDemoCustomer()
                .addProductToCart("round-gizmo-GZ-2644-p", "GZ-2644")
                .checkoutWithOfflinePayment();

        // 2. desktop: dispatcher finds the order, picks a warehouse from the LOV, sets the date, saves
        desktopSteps
                .orderFromShopIsVisible("DemoCustomer")
                .dispatch("Web Store", deliveryDate, note);

        // 3. web: back-office shows what the desktop saved
        Page backOffice = newActor(AdminSession.storageState(browser));
        new BackOfficeSteps(backOffice, scenario)
                .verifyDesktopDispatch(deliveryDate, note);
    }
}
