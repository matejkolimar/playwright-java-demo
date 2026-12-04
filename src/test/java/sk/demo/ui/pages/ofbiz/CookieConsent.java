package sk.demo.ui.pages.ofbiz;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Component object for the e-shop GDPR cookie modal.
 * Quirk: it fades in ~1 s AFTER page load and then swallows clicks. OFBiz uses javascript: links,
 * so a swallowed click fails silently (no error, the page just does not move). Accept it once per context.
 */
public class CookieConsent {
    private final Page page;
    private final Locator modal;

    public CookieConsent(Page page) {
        this.page = page;
        this.modal = page.locator("#bs-gdpr-cookies-modal.show");
    }

    public void acceptIfShown() {
        try {
            modal.waitFor(new Locator.WaitForOptions().setTimeout(3000));
        } catch (TimeoutError notShown) {
            return;
        }
        modal.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Accept")).click();
        modal.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN));
    }
}
