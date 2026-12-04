package sk.demo.ui.pages.modules;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Module "Plánovanie dodávok": printable "Detail dodávky" (the real project prints a PDF here). */
public class DeliveryDetailPage {
    private final Page page;

    public DeliveryDetailPage(Page page) { this.page = page; }

    public Locator field(String name) { return page.locator("td[data-field='" + name + "']"); }
}
