package sk.demo.ui.pages.ofbiz.shop;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.pages.ofbiz.CookieConsent;

/** Multi-step checkout wizard: 1) address  2) shipping  3) payment  4) final review. Same URL for all steps. */
public class CheckoutPage {
    private final Page page;
    private final CookieConsent cookies;

    public CheckoutPage(Page page) {
        this.page = page;
        this.cookies = new CookieConsent(page);
    }

    public Locator stepHeading(String text) {
        return page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(text)); // substring match; careful: Pattern.quote() (\Q..\E) does not work, Playwright evaluates regex in JS
    }

    public Locator addressStep() { return stepHeading("Where shall we ship it?"); }
    public Locator shippingStep() { return stepHeading("How shall we ship it?"); }
    public Locator paymentStep() { return stepHeading("How shall you pay?"); }
    public Locator reviewStep() { return stepHeading("Final Checkout Review"); }

    public void next() {
        cookies.acceptIfShown();
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Next").setExact(true)).click();
    }

    /** @param methodValue radio value, e.g. "GROUND@UPS" (labels are not linked to the radios in OFBiz) */
    public void chooseShipping(String methodValue) {
        page.locator("input[name=shipping_method][value='" + methodValue + "']").check();
    }

    /** @param paymentValue radio value, e.g. "EXT_OFFLINE" = Mail Check/Money Order */
    public void choosePayment(String paymentValue) {
        page.locator("input[name=checkOutPaymentId][value='" + paymentValue + "']").check();
    }

    public void continueToReview() {
        cookies.acceptIfShown();
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Continue to Final Order Review")).click();
    }


    public OrderConfirmationPage submitOrder() {
        cookies.acceptIfShown();
        page.getByText("Submit Order", new Page.GetByTextOptions().setExact(true)).first().click();
        return new OrderConfirmationPage(page);
    }
}
