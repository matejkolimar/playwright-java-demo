package sk.demo.ui.pages.modules;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.config.Config;

import java.time.LocalDate;

/** Module "Plánovanie dodávok", tab Plánované dodávky: filter + table of planned deliveries. */
public class PlannedDeliveriesPage {
    private final Page page;

    public PlannedDeliveriesPage(Page page) { this.page = page; }

    public PlannedDeliveriesPage open() {
        page.navigate(Config.modulesUrl() + "/plan/dodavky");
        return this;
    }

    public PlannedDeliveriesPage filter(LocalDate from, LocalDate to, String orderId) {
        page.getByLabel("Dátum dodávky od *").fill(from.toString());
        page.getByLabel("Dátum dodávky do *").fill(to.toString());
        page.getByLabel("Číslo dokladu").fill(orderId);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Vykonať")).click();
        return this;
    }

    /** Row of an order line, e.g. "WSCO10005 | 00001". */
    public Locator rowFor(String orderId) {
        return page.locator("#planned tbody tr").filter(new Locator.FilterOptions().setHasText(orderId + " | "));
    }

    public Locator count() { return page.getByTestId("count"); }
}
