package sk.demo.ui.pages.ofbiz.shop;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.config.Config;
import sk.demo.ui.pages.ofbiz.CookieConsent;

public class CartPage {
    private final Page page;

    public CartPage(Page page) { this.page = page; }

    public CartPage open() {
        page.navigate(Config.ofbizUrl() + "/ecommerce/control/showcart");
        new CookieConsent(page).acceptIfShown();
        return this;
    }

    /** Cart line by product id, e.g. "GZ-2644". */
    public Locator line(String productId) {
        return page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName(productId + " - "));
    }

    public CheckoutPage checkout() {
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Check out").setExact(true)).first().click();
        return new CheckoutPage(page);
    }
}
