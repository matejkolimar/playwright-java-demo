package sk.demo.ui.scenarios.desktop;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Epic("Desktop (Forms stand-in)")
@Feature("Hlášky formulára")
@Tag("desktop") @Tag("negative")
class DesktopValidationTest extends DesktopBase {

    @Test
    @DisplayName("DSK-02 Hlášky FRM: prázdny dopyt, neexistujúca objednávka, uloženie bez zmien")
    void frmMessages() {
        desktopSteps
                .openOrdersForm()
                .emptyQueryIsRejected()
                .unknownOrderShowsNoRecords("NOPE404")
                .saveWithoutChangesIsRejected();
    }
}
