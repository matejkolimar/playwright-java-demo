package sk.demo.ui.pages.ofbiz.backoffice;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import sk.demo.ui.config.Config;

/** Order Manager > order detail. */
public class OrderViewPage {
    private final Page page;

    public OrderViewPage(Page page) { this.page = page; }

    public OrderViewPage open(String orderId) {
        page.navigate(Config.ofbizUrl() + "/ordermgr/control/orderview?orderId=" + orderId);
        return this;
    }

    /** Title bar of the order screenlet, e.g. "Sales Order Nbr WSCO10012". */
    public Locator title(String orderId) {
        return page.getByText("Sales Order Nbr " + orderId);
    }

    /** "Order Items" section. Screenlets have no ids, so we anchor on the section title and go up to the container. */
    public Locator itemsSection() {
        return page.locator(".screenlet").filter(new Locator.FilterOptions()
                .setHas(page.locator(".screenlet-title-bar", new Page.LocatorOptions().setHasText("Order Items"))));
    }

    public Locator customerSection() {
        return page.locator(".screenlet").filter(new Locator.FilterOptions()
                .setHas(page.locator(".screenlet-title-bar", new Page.LocatorOptions().setHasText("Contact Information"))));
    }

    public Locator status() {
        return page.locator(".screenlet").filter(new Locator.FilterOptions().setHasText("Status History")).first();
    }

    /** "Notes" screenlet, internal and public order notes. */
    public Locator notesSection() {
        return page.locator(".screenlet").filter(new Locator.FilterOptions()
                .setHas(page.locator(".screenlet-title-bar", new Page.LocatorOptions().setHasText("Notes"))));
    }

    /** Value cell next to the "Estimated Delivery Date" label of the ship group, e.g. "Dec 9, 2026". */
    public Locator estimatedDeliveryDate() {
        return page.locator("tr:has(> td > span.label:has-text('Estimated Delivery Date')) > td:nth-child(2)").first();
    }
}
