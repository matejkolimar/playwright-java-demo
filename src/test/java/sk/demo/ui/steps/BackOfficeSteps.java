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
        sk.demo.ui.core.Demo.registerFront("Back-office", page::bringToFront);
    }

    public BackOfficeSteps verifyOrderFromShop(String productId, String customerPartyId) {
        String orderId = ctx.get(ScenarioContext.Key.ORDER_ID, String.class);
        sk.demo.ui.core.Demo.step("Back-office: objednávka " + orderId + " existuje a sedí", () -> {
            OrderViewPage order = new OrderViewPage(page).open(orderId);
            assertThat(order.title(orderId)).isVisible();
            assertThat(order.status()).containsText("Created");
            assertThat(order.itemsSection()).containsText(productId);
            assertThat(order.customerSection()).containsText(customerPartyId);
        });
        return this;
    }

    /**
     * Final check of the long flow: the order approved in the desktop app and scheduled in the planning module
     * shows status Approved, the slot date as estimated delivery date and an internal note with the delivery id.
     */
    public BackOfficeSteps verifyApprovedAndScheduled(String planId, java.time.LocalDate slotDate, String slotTime, String carrier) {
        String orderId = ctx.get(ScenarioContext.Key.ORDER_ID, String.class);
        sk.demo.ui.core.Demo.step("Back-office: objednávka " + orderId + " je Approved, dodávka " + planId + " naplánovaná na " + slotDate + " " + slotTime, () -> {
            OrderViewPage order = new OrderViewPage(page).open(orderId);
            assertThat(order.title(orderId)).isVisible();
            assertThat(order.status()).containsText("Approved");
            assertThat(order.estimatedDeliveryDate()).hasText(usDate(slotDate)); // OFBiz formats by the user's locale (en_US)
            assertThat(order.notesSection()).containsText(planId);
            assertThat(order.notesSection()).containsText(slotDate + " " + slotTime);
            assertThat(order.notesSection()).containsText(carrier);
            assertThat(order.notesSection()).containsText("Internal Note");
        });
        return this;
    }

    /** Used by the deliberately failing demo test: expects a delivery date that nobody has set yet. */
    public BackOfficeSteps verifyApprovedWithDeliveryDate(java.time.LocalDate expected) {
        String orderId = ctx.get(ScenarioContext.Key.ORDER_ID, String.class);
        sk.demo.ui.core.Demo.step("Back-office: objednávka " + orderId + " je Approved a má dátum doručenia " + expected, () -> {
            OrderViewPage order = new OrderViewPage(page).open(orderId);
            assertThat(order.status()).containsText("Approved");
            assertThat(order.estimatedDeliveryDate()).hasText(usDate(expected));
        });
        return this;
    }

    private static String usDate(java.time.LocalDate d) {
        return d.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.US));
    }

    public BackOfficeSteps findPartyByLastName(String lastName, int minRows) {
        sk.demo.ui.core.Demo.step("Back-office: hľadať zákazníka podľa priezviska '" + lastName + "'", () -> {
            FindPartyPage find = new FindPartyPage(page).open().searchByLastName(lastName);
            assertThat(find.resultRows().first()).isVisible();
            org.assertj.core.api.Assertions.assertThat(find.resultRows().count()).isGreaterThanOrEqualTo(minRows);
        });
        return this;
    }

    public BackOfficeSteps partyRowShouldShow(String lastName, String expectedText) {
        sk.demo.ui.core.Demo.step("Back-office: vo výsledkoch je '" + expectedText + "'", () ->
                assertThat(new FindPartyPage(page).row(lastName).first()).containsText(expectedText));
        return this;
    }

    public BackOfficeSteps createCustomer(CustomerData customer) {
        sk.demo.ui.core.Demo.step("Back-office: vytvoriť zákazníka " + customer.fullName() + " (login " + customer.username() + ")", () -> {
            new NewCustomerPage(page).open().fill(customer).save();
            ctx.put(ScenarioContext.Key.CUSTOMER, customer);
        });
        return this;
    }

    public void loginShouldFail(String user, String wrongPassword) {
        // NON-existing user on purpose, see ShopSteps#loginShouldFail (account lockout)
        sk.demo.ui.core.Demo.step("Back-office: prihlásenie neexistujúceho používateľa " + user, () -> {
            BackOfficeLoginPage login = new BackOfficeLoginPage(page).open("partymgr");
            login.loginAs(user, wrongPassword);
            assertThat(login.loginButton()).isVisible();
            assertThat(login.logoutLink()).not().isAttached();
        });
    }
}
