package sk.demo.ui.steps;

import com.microsoft.playwright.Page;
import io.qameta.allure.Allure;
import sk.demo.ui.core.ScenarioContext;
import sk.demo.ui.data.OwnerData;
import sk.demo.ui.pages.petclinic.*;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class PetClinicSteps {
    private final Page page;
    private final ScenarioContext ctx;

    public PetClinicSteps(Page page, ScenarioContext ctx) {
        this.page = page;
        this.ctx = ctx;
    }

    public PetClinicSteps createOwner(OwnerData owner) {
        sk.demo.ui.core.Demo.step("PetClinic: nový majiteľ " + owner.lastName(), () -> {
            new OwnerFormPage(page).open().fill(owner).submit();
            OwnerDetailPage detail = new OwnerDetailPage(page);
            assertThat(detail.heading()).isVisible();
            assertThat(detail.ownerName()).hasText(owner.firstName() + " " + owner.lastName());
            ctx.put(ScenarioContext.Key.OWNER, owner);
        });
        return this;
    }

    public PetClinicSteps addPet(String name, String birthDateIso, String type) {
        sk.demo.ui.core.Demo.step("PetClinic: pridať zviera " + name, () -> {
            new OwnerDetailPage(page).addNewPet();
            new PetFormPage(page).addPet(name, birthDateIso, type);
            assertThat(new OwnerDetailPage(page).pet(name)).containsText(type);
        });
        return this;
    }

    public PetClinicSteps addVisit(String petName, String description) {
        sk.demo.ui.core.Demo.step("PetClinic: návšteva pre " + petName, () -> {
            new OwnerDetailPage(page).addVisitFor(petName);
            new VisitFormPage(page).addVisit(description);
            assertThat(new OwnerDetailPage(page).visitsOf(petName)).containsText(description);
        });
        return this;
    }

    public PetClinicSteps findOwnerAndSeePet(String petName) {
        OwnerData owner = ctx.get(ScenarioContext.Key.OWNER, OwnerData.class);
        sk.demo.ui.core.Demo.step("PetClinic: nájsť majiteľa cez vyhľadávanie", () -> {
            new FindOwnersPage(page).open().search(owner.lastName());
            OwnerDetailPage detail = new OwnerDetailPage(page); // single hit redirects straight to detail
            assertThat(detail.heading()).isVisible();
            assertThat(detail.pet(petName)).isVisible();
        });
        return this;
    }
}
