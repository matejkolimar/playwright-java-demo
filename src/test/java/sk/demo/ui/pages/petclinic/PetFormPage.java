package sk.demo.ui.pages.petclinic;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class PetFormPage {
    private final Page page;

    public PetFormPage(Page page) { this.page = page; }

    public void addPet(String name, String birthDateIso, String type) {
        page.getByLabel("Name").fill(name);
        page.getByLabel("Birth Date").fill(birthDateIso);
        page.getByLabel("Type").selectOption(type);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Add New Pet")).click();
    }
}
