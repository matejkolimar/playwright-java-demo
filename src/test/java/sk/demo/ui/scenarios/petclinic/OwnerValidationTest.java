package sk.demo.ui.scenarios.petclinic;

import io.qameta.allure.Allure;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.data.OwnerData;
import sk.demo.ui.pages.petclinic.FindOwnersPage;
import sk.demo.ui.pages.petclinic.OwnerFormPage;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

@Epic("PetClinic")
@Feature("Validácie")
@Tag("petclinic") @Tag("negative") @Tag("regression")
class OwnerValidationTest extends PetClinicBase {

    @Test
    @DisplayName("PC-02 Formulár majiteľa: prázdne priezvisko a zlý telefón")
    void ownerFormShowsValidationErrors() {
        OwnerFormPage form = new OwnerFormPage(page).open();
        Allure.step("Vyplniť formulár bez priezviska a s telefónom '12ab'", () ->
                form.fill(OwnerData.random().withLastName("").withTelephone("12ab")).submit());
        Allure.step("Formulár zostane otvorený a ukáže chyby pri poliach", () -> {
            assertThat(form.errorFor("lastName")).hasText("must not be blank");
            assertThat(form.errorFor("telephone")).containsText("10-digit");
            assertThat(form.errorFor("firstName")).hasCount(0);
        });
    }

    @Test
    @DisplayName("PC-03 Hľadanie neexistujúceho majiteľa")
    void searchUnknownOwner() {
        FindOwnersPage find = new FindOwnersPage(page).open();
        find.search("Neexistuje" + System.nanoTime());
        assertThat(find.notFoundMessage()).isVisible();
    }
}
