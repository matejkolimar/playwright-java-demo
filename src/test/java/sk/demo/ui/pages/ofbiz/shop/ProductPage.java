package sk.demo.ui.pages.ofbiz.shop;

import com.microsoft.playwright.Page;
import sk.demo.ui.config.Config;
import sk.demo.ui.pages.ofbiz.CookieConsent;

public class ProductPage {
    private final Page page;

    public ProductPage(Page page) { this.page = page; }

    /** @param seoPath e.g. "round-gizmo-GZ-2644-p" */
    public ProductPage open(String seoPath) {
        page.navigate(Config.ofbizUrl() + "/ecommerce/" + seoPath);
        new CookieConsent(page).acceptIfShown();
        return this;
    }

    public void addToCart() {
        // The page has several "Add to Cart" links (related products, quick reorder).
        // The main one calls addItem() which POSTs the form. Wait until that page has loaded,
        // otherwise our next navigate() gets "interrupted by another navigation".
        page.locator("a[href='javascript:addItem()']").click();
        page.waitForURL(url -> url.contains("/control/additem"));
    }
}
