package sk.demo.ui.scenarios.ofbiz;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.core.BaseTest;
import sk.demo.ui.core.ScenarioContext;
import sk.demo.ui.data.CustomerData;
import sk.demo.ui.pages.ofbiz.backoffice.AdminSession;
import sk.demo.ui.steps.BackOfficeSteps;
import sk.demo.ui.steps.ShopSteps;

@Epic("OFBiz")
@Feature("Zákazníci")
@Tag("ofbiz") @Tag("cross-app") @Tag("regression")
class NewCustomerCrossAppTest extends BaseTest {

    @Test
    @DisplayName("OFB-03 Zákazník založený v back-office sa prihlási do e-shopu")
    void customerCreatedInBackOfficeCanLogIntoShop() {
        CustomerData customer = CustomerData.random().build();

        new BackOfficeSteps(newActor(AdminSession.storageState(browser)), scenario)
                .createCustomer(customer)
                .findPartyByLastName(customer.lastName(), 1)
                .partyRowShouldShow(customer.lastName(), customer.lastName() + ", " + customer.firstName());

        CustomerData created = scenario.get(ScenarioContext.Key.CUSTOMER, CustomerData.class);
        new ShopSteps(page, scenario)
                .loginAs(created.username(), created.password(), created.fullName());
    }
}
