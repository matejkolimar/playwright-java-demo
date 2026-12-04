package sk.demo.ui.scenarios.ofbiz;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.data.TestData;
import sk.demo.ui.core.BaseTest;
import sk.demo.ui.steps.BackOfficeSteps;
import sk.demo.ui.steps.ShopSteps;

@Epic("OFBiz")
@Feature("Prihlásenie")
@Tag("ofbiz") @Tag("negative") @Tag("regression")
class LoginNegativeTest extends BaseTest {

    @Test
    @DisplayName("OFB-04a Back-office nepustí neexistujúceho používateľa")
    void backOfficeRejectsUnknownUser() {
        new BackOfficeSteps(page, scenario).loginShouldFail("nobody" + TestData.unique(), "zle-heslo");
    }

    @Test
    @DisplayName("OFB-04b E-shop nepustí neexistujúceho používateľa a ukáže chybu")
    void shopRejectsUnknownUser() {
        new ShopSteps(page, scenario).loginShouldFail("nobody" + TestData.unique(), "zle-heslo");
    }
}
