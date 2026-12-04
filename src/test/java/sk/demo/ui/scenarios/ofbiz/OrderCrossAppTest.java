package sk.demo.ui.scenarios.ofbiz;

import com.microsoft.playwright.Page;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.core.BaseTest;
import sk.demo.ui.pages.ofbiz.backoffice.AdminSession;
import sk.demo.ui.steps.BackOfficeSteps;
import sk.demo.ui.steps.ShopSteps;

@Epic("OFBiz")
@Feature("Objednávky")
@Tag("ofbiz") @Tag("cross-app") @Tag("smoke")
class OrderCrossAppTest extends BaseTest {

    @Test
    @DisplayName("OFB-01 Objednávka z e-shopu je viditeľná v back-office")
    void orderFromShopIsVisibleInBackOffice() {
        // app A: customer in the e-shop
        new ShopSteps(page, scenario)
                .loginAsDemoCustomer()
                .addProductToCart("round-gizmo-GZ-2644-p", "GZ-2644")
                .checkoutWithOfflinePayment();

        // app B: admin in the back-office, separate browser context, login reused from storageState
        Page backOffice = newActor(AdminSession.storageState(browser));
        new BackOfficeSteps(backOffice, scenario)
                .verifyOrderFromShop("GZ-2644", "DemoCustomer");
    }
}
