package sk.demo.ui.pages.petclinic;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/** /owners/{id}: owner table + "Pets and Visits". */
public class OwnerDetailPage {
    private final Page page;

    public OwnerDetailPage(Page page) { this.page = page; }

    public Locator heading() {
        return page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Owner Information"));
    }

    public Locator ownerName() {
        return page.getByRole(AriaRole.ROW, new Page.GetByRoleOptions().setName("Name")).getByRole(AriaRole.CELL).last();
    }

    /** One pet block (definition list) by pet name. */
    public Locator pet(String name) {
        return page.locator("dl").filter(new Locator.FilterOptions().setHasText(name));
    }

    /** The visits table that belongs to a pet: same table row as the pet block. */
    public Locator visitsOf(String petName) {
        return page.locator("table.table-striped > tbody > tr").filter(new Locator.FilterOptions().setHas(pet(petName)))
                .locator("table.table-condensed");
    }

    public void addNewPet() {
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Add New Pet")).click();
    }

    public void addVisitFor(String petName) {
        page.locator("table.table-striped > tbody > tr").filter(new Locator.FilterOptions().setHas(pet(petName)))
                .getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Add Visit")).click();
    }
}
