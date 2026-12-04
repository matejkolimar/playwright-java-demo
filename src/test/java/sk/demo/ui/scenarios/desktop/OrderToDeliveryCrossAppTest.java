package sk.demo.ui.scenarios.desktop;

import com.microsoft.playwright.Page;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sk.demo.ui.core.ScenarioContext.Key;
import sk.demo.ui.pages.ofbiz.backoffice.AdminSession;
import sk.demo.ui.steps.BackOfficeSteps;
import sk.demo.ui.steps.ModuleSteps;
import sk.demo.ui.steps.ShopSteps;

import java.time.LocalDate;

@Epic("Desktop (Forms stand-in)")
@Feature("Od objednávky po naplánovanú dodávku")
@Tag("desktop") @Tag("cross-app") @Tag("smoke-long")
class OrderToDeliveryCrossAppTest extends DesktopBase {

    /**
     * Follows the sequence of a real long flow: create a document in the Forms application, add data in a web module,
     * approve in Forms, run requests in Forms, schedule in another web module, check the result everywhere.
     * Web (e-shop) -> desktop -> web (module) -> desktop -> web (module) -> desktop -> web (module) -> desktop -> web (back-office).
     */
    @Test
    @DisplayName("DSK-01 Od objednávky v e-shope po naplánovanú dodávku (web, desktop, moduly)")
    void orderToScheduledDelivery() {
        LocalDate required = LocalDate.now().plusDays(5);
        LocalDate slotDay = firstDayWithoutSlots(required.plusDays(2)); // repeated runs on one database still start with an empty schedule

        // 1. web: customer orders in the e-shop
        new ShopSteps(page, scenario)
                .loginAsDemoCustomer()
                .addProductToCart("round-gizmo-GZ-2644-p", "GZ-2644")
                .checkoutWithOfflinePayment();

        // 2. desktop: dispatcher finds the order and releases the line to logistics (LOV, grid, "Údaje riadku")
        desktopSteps
                .openOrdersForm()
                .findOrderFromShop("Demo Customer", "GZ-2644")
                .releaseLineToLogistics("Web Store", required, "Dunaj");

        // 3. web module: the certification record, required before the order can be approved
        Page modules = newActor(null);
        ModuleSteps moduleSteps = new ModuleSteps(modules, scenario)
                .addCertificationRecord("ISCC EU", "EU-ISCC-DEMO-" + (System.currentTimeMillis() % 100000), "SK021 Trnavský kraj");

        // 4. desktop: approve, then switch the responsibility and run the request that creates planned deliveries
        desktopSteps
                .approve()
                .switchToLogistics()
                .generatePlannedDeliveries(LocalDate.now(), required.plusDays(10));

        // 5. web module: the planned delivery is there, but there are no slots yet
        moduleSteps
                .plannedDeliveryExists(LocalDate.now(), required.plusDays(10))
                .noSlotsGeneratedYet(slotDay);

        // 6. desktop: generate the slots
        desktopSteps.generateSlots(slotDay, slotDay);

        // 7. web module: put the delivery into a slot, check the detail
        moduleSteps.scheduleDelivery(slotDay, "16:00", "Dunaj Cargo s.r.o.");

        // 8. desktop: the order shows the scheduled delivery under "Referenčné doklady"
        desktopSteps
                .switchToSales()
                .orderShowsScheduledDelivery(scenario.get(Key.PLAN_ID, String.class));

        // 9. web: OFBiz back-office shows the result: Approved, delivery date, internal note
        Page backOffice = newActor(AdminSession.storageState(browser));
        new BackOfficeSteps(backOffice, scenario)
                .verifyApprovedAndScheduled(scenario.get(Key.PLAN_ID, String.class), slotDay, "16:00", "Dunaj Cargo s.r.o.");
    }
}
