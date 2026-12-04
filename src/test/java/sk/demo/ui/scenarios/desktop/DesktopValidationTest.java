package sk.demo.ui.scenarios.desktop;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Epic("Desktop (Forms stand-in)")
@Feature("Dispečing objednávok")
@Tag("desktop") @Tag("negative")
class DesktopValidationTest extends DesktopBase {

    @Test
    @DisplayName("DSK-02 Neexistujúca objednávka a Save bez záznamu")
    void unknownOrderAndEmptySave() {
        desktopSteps
                .unknownOrderShowsNoRecords("NOPE404")
                .saveWithoutQueryIsRejected();
    }
}
