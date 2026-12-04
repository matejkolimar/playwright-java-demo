package sk.demo.ui.scenarios.petclinic;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.data.OwnerData;
import sk.demo.ui.steps.PetClinicSteps;

@Epic("PetClinic")
@Feature("Majitelia a zvieratá")
@Tag("petclinic") @Tag("smoke")
class OwnerPetVisitTest extends PetClinicBase {

    @Test
    @DisplayName("PC-01 Majiteľ, zviera a návšteva, potom nájdenie cez vyhľadávanie")
    void ownerPetVisitAndSearch() {
        new PetClinicSteps(page, scenario)
                .createOwner(OwnerData.random())
                .addPet("Rex", "2020-05-01", "dog")
                .addVisit("Rex", "Ročná prehliadka")
                .findOwnerAndSeePet("Rex");
    }
}
