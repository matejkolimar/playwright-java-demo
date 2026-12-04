package sk.demo.ui.pages.petclinic;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.config.Config;

public class FindOwnersPage {
    private final Page page;

    public FindOwnersPage(Page page) { this.page = page; }

    public FindOwnersPage open() {
        page.navigate(Config.petclinicUrl() + "/owners/find");
        return this;
    }

    public void search(String lastName) {
        // the input has no <label>, only name/id -> css by id
        page.locator("#lastName").fill(lastName);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Find Owner")).click();
    }

    public Locator notFoundMessage() {
        return page.getByText("has not been found");
    }
}
