package sk.demo.ui.pages.modules;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.config.Config;

/** Module "Certifikácie", tab Doklady: search an order, pick a line, list/add certification records. */
public class CertDocumentsPage {
    private final Page page;

    public CertDocumentsPage(Page page) { this.page = page; }

    public CertDocumentsPage open() {
        page.navigate(Config.modulesUrl() + "/cert/doklady");
        return this;
    }

    public CertDocumentsPage search(String orderId) {
        page.getByLabel("Číslo objednávky").fill(orderId);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Vykonať")).first().click();
        return this;
    }

    public Locator documentStatus() { return page.locator("#doc-status"); }
    public Locator documentOrder() { return page.locator("#doc-order"); }
    public Locator records() { return page.locator("#records tbody tr"); }
    public Locator message() { return page.getByTestId("message"); }

    public void newRecord() {
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Nový záznam")).click();
    }
}
