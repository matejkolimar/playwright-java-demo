package sk.demo.ui.pages.ofbiz.backoffice;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.config.Config;

/** Party Manager > Find Party. */
public class FindPartyPage {
    private final Page page;

    public FindPartyPage(Page page) { this.page = page; }

    public FindPartyPage open() {
        page.navigate(Config.ofbizUrl() + "/partymgr/control/findparty");
        return this;
    }

    public FindPartyPage searchByLastName(String lastName) {
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Last Name").setExact(true)).fill(lastName);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Search").setExact(true)).click();
        return this;
    }

    /** Data rows of the result grid (direct children only: cells contain nested layout tables). Each row links to the party profile. */
    public Locator resultRows() {
        return page.locator("table.basic-table > tbody > tr").filter(new Locator.FilterOptions()
                .setHas(page.locator("a[href*='viewprofile?partyId=']")));
    }

    public Locator row(String text) {
        return resultRows().filter(new Locator.FilterOptions().setHasText(text));
    }
}
