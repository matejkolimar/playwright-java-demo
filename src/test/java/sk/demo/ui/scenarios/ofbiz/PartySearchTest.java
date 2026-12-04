package sk.demo.ui.scenarios.ofbiz;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.core.BaseTest;
import sk.demo.ui.pages.ofbiz.backoffice.AdminSession;
import sk.demo.ui.steps.BackOfficeSteps;

@Epic("OFBiz")
@Feature("Zákazníci")
@Tag("ofbiz") @Tag("smoke")
class PartySearchTest extends BaseTest {

    @Test
    @DisplayName("OFB-02 Vyhľadanie existujúceho zákazníka podľa priezviska")
    void findExistingCustomerByLastName() {
        new BackOfficeSteps(newActor(AdminSession.storageState(browser)), scenario)
                .findPartyByLastName("Customer", 3)
                .partyRowShouldShow("DemoCustomer", "Customer, Demo");
    }
}
