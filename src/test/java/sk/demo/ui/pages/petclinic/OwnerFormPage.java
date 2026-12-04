package sk.demo.ui.pages.petclinic;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.config.Config;
import sk.demo.ui.data.OwnerData;

/** /owners/new. Labels are properly linked (label for=...), so getByLabel works everywhere. */
public class OwnerFormPage {
    private final Page page;

    public OwnerFormPage(Page page) { this.page = page; }

    public OwnerFormPage open() {
        page.navigate(Config.petclinicUrl() + "/owners/new");
        return this;
    }

    public OwnerFormPage fill(OwnerData o) {
        page.getByLabel("First Name").fill(o.firstName());
        page.getByLabel("Last Name").fill(o.lastName());
        page.getByLabel("Address").fill(o.address());
        page.getByLabel("City").fill(o.city());
        page.getByLabel("Telephone").fill(o.telephone());
        return this;
    }

    public void submit() {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Add Owner")).click();
    }

    /**
     * Validation message under a field. The whole form is wrapped in another .form-group, so we anchor on the
     * .col-sm-10 wrapper that holds exactly one input and its .help-inline span.
     */
    public Locator errorFor(String field) {
        return page.locator(".col-sm-10")
                .filter(new Locator.FilterOptions().setHas(page.locator("#" + field)))
                .locator(".help-inline");
    }
}
