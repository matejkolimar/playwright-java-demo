package sk.demo.ui.steps;

import com.microsoft.playwright.Page;
import io.qameta.allure.Allure;
import sk.demo.ui.config.Config;
import sk.demo.ui.core.ScenarioContext;
import sk.demo.ui.pages.ofbiz.shop.*;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Business steps in the OFBiz e-shop (/ecommerce). Readable from the scenario, page details stay in page objects. */
public class ShopSteps {
    private final Page page;
    private final ScenarioContext ctx;

    public ShopSteps(Page page, ScenarioContext ctx) {
        this.page = page;
        this.ctx = ctx;
        sk.demo.ui.core.Demo.registerFront("E-shop", page::bringToFront);
    }

    public ShopSteps loginAsDemoCustomer() {
        return loginAs(Config.get("ofbiz.shop.user"), Config.get("ofbiz.shop.password"), "Demo Customer");
    }

    public ShopSteps loginAs(String user, String password, String expectedName) {
        sk.demo.ui.core.Demo.step("E-shop: prihlásenie ako " + user, () -> {
            ShopLoginPage login = new ShopLoginPage(page).open();
            login.loginAs(user, password);
            failFastIfAccountLocked(login);
            assertThat(page.getByText("Welcome " + expectedName + "!")).isVisible();
        });
        return this;
    }

    /** OFBiz disables an account for 5 min after failed logins (anyone on the public demo can trigger it). */
    private void failFastIfAccountLocked(ShopLoginPage login) {
        page.waitForLoadState();
        if (login.errorMessage().count() > 0 && login.errorMessage().innerText().contains("has been disabled")) {
            throw new AssertionError("OFBiz account is temporarily locked (5 min after failed logins): "
                    + login.errorMessage().innerText().replaceAll("\\s+", " "));
        }
    }

    public ShopSteps addProductToCart(String seoPath, String productId) {
        sk.demo.ui.core.Demo.step("E-shop: pridať " + productId + " do košíka", () -> {
            new ProductPage(page).open(seoPath).addToCart();
            CartPage cart = new CartPage(page).open();
            assertThat(cart.line(productId)).isVisible();
        });
        return this;
    }

    /** Address -> shipping -> payment -> review -> submit. Stores the order number in ScenarioContext. */
    public ShopSteps checkoutWithOfflinePayment() {
        sk.demo.ui.core.Demo.step("E-shop: checkout (UPS Ground, platba offline) a odoslanie objednávky", () -> {
            CheckoutPage checkout = new CartPage(page).checkout();
            assertThat(checkout.addressStep()).isVisible();
            checkout.next();
            assertThat(checkout.shippingStep()).isVisible();
            checkout.chooseShipping("GROUND@UPS");
            checkout.next();
            assertThat(checkout.paymentStep()).isVisible();
            checkout.choosePayment("EXT_OFFLINE");
            checkout.continueToReview();
            assertThat(checkout.reviewStep()).isVisible();
            String orderId = checkout.submitOrder().orderId();
            ctx.put(ScenarioContext.Key.ORDER_ID, orderId);
            Allure.parameter("orderId", orderId);
        });
        return this;
    }

    /**
     * Use a NON-existing user. OFBiz locks a real account for 5 minutes after failed logins,
     * which then breaks every other test that uses it (we hit this on the shared demo).
     */
    public void loginShouldFail(String user, String password) {
        sk.demo.ui.core.Demo.step("E-shop: prihlásenie neexistujúceho používateľa " + user, () -> {
            ShopLoginPage login = new ShopLoginPage(page).open();
            login.loginAs(user, password);
            assertThat(login.errorMessage()).containsText("The Following Errors Occurred");
            assertThat(login.loginButton()).isVisible();
        });
    }
}
