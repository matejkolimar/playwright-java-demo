package sk.demo.ui.steps;

import com.microsoft.playwright.Page;
import io.qameta.allure.Allure;
import sk.demo.ui.core.ScenarioContext;
import sk.demo.ui.data.CustomerData;
import sk.demo.ui.pages.ofbiz.backoffice.*;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Business steps in the OFBiz back-office (/ordermgr, /partymgr). Expects a page that is already logged in (storageState). */
public class BackOfficeSteps {
    private final Page page;
    private final ScenarioContext ctx;

    public BackOfficeSteps(Page page, ScenarioContext ctx) {
        this.page = page;
        this.ctx = ctx;
    }

    public BackOfficeSteps verifyOrderFromShop(String productId, String customerPartyId) {
        String orderId = ctx.get(ScenarioContext.Key.ORDER_ID, String.class);
        Allure.step("Back-office: objednávka " + orderId + " existuje a sedí", () -> {
            OrderViewPage order = new OrderViewPage(page).open(orderId);
            assertThat(order.title(orderId)).isVisible();
            assertThat(order.status()).containsText("Created");
            assertThat(order.itemsSection()).containsText(productId);
            assertThat(order.customerSection()).containsText(customerPartyId);
        });
        return this;
    }

    /** Checks what the desktop app wrote straight into the DB: the web back-office has to show it. */
    public BackOfficeSteps verifyDesktopDispatch(java.time.LocalDate deliveryDate, String note) {
        String orderId = ctx.get(ScenarioContext.Key.ORDER_ID, String.class);
        // OFBiz formats dates by the user's locale; admin has en_US -> "Dec 9, 2026"
        String shown = deliveryDate.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.US));
        Allure.step("Back-office: objednávka " + orderId + " má dátum doručenia " + shown + " a poznámku z desktopu", () -> {
            OrderViewPage order = new OrderViewPage(page).open(orderId);
            assertThat(order.title(orderId)).isVisible();
            assertThat(order.estimatedDeliveryDate()).hasText(shown);
            assertThat(order.notesSection()).containsText(note);
            assertThat(order.notesSection()).containsText("Internal Note");
        });
        return this;
    }

    public BackOfficeSteps findPartyByLastName(String lastName, int minRows) {
        Allure.step("Back-office: hľadať zákazníka podľa priezviska '" + lastName + "'", () -> {
            FindPartyPage find = new FindPartyPage(page).open().searchByLastName(lastName);
            assertThat(find.resultRows().first()).isVisible();
            org.assertj.core.api.Assertions.assertThat(find.resultRows().count()).isGreaterThanOrEqualTo(minRows);
        });
        return this;
    }

    public BackOfficeSteps partyRowShouldShow(String lastName, String expectedText) {
        Allure.step("Back-office: vo výsledkoch je '" + expectedText + "'", () ->
                assertThat(new FindPartyPage(page).row(lastName).first()).containsText(expectedText));
        return this;
    }

    public BackOfficeSteps createCustomer(CustomerData customer) {
        Allure.step("Back-office: vytvoriť zákazníka " + customer.fullName() + " (login " + customer.username() + ")", () -> {
            new NewCustomerPage(page).open().fill(customer).save();
            ctx.put(ScenarioContext.Key.CUSTOMER, customer);
        });
        return this;
    }

    public void loginShouldFail(String user, String wrongPassword) {
        // NON-existing user on purpose, see ShopSteps#loginShouldFail (account lockout)
        Allure.step("Back-office: prihlásenie neexistujúceho používateľa " + user, () -> {
            BackOfficeLoginPage login = new BackOfficeLoginPage(page).open("partymgr");
            login.loginAs(user, wrongPassword);
            assertThat(login.loginButton()).isVisible();
            assertThat(login.logoutLink()).not().isAttached();
        });
    }
}
