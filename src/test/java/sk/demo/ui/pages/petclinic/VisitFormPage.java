package sk.demo.ui.pages.petclinic;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class VisitFormPage {
    private final Page page;

    public VisitFormPage(Page page) { this.page = page; }

    /** Date is pre-filled with today; we only set the description. */
    public void addVisit(String description) {
        page.getByLabel("Description").fill(description);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Add Visit")).click();
    }
}
