package sk.demo.ui.steps;

import io.qameta.allure.Allure;
import sk.demo.ui.config.Config;
import sk.demo.ui.core.Demo;
import sk.demo.ui.core.ScenarioContext;
import sk.demo.ui.core.ScenarioContext.Key;
import sk.demo.ui.desktop.FormsDriver;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Business steps in the Forms-like desktop application. All step names start with "Desktop:" (the demo recording raises the window by that). */
public class DesktopSteps {
    private final FormsDriver desktop;
    private final ScenarioContext ctx;
    private final Path shotDir;

    public DesktopSteps(FormsDriver desktop, ScenarioContext ctx, String testName) {
        this.desktop = desktop;
        this.ctx = ctx;
        this.shotDir = Paths.get(Config.get("artifacts.dir"), "desktop", testName);
        Demo.registerFront("Desktop", desktop::toFront);
    }

    public DesktopSteps openOrdersForm() {
        sk.demo.ui.core.Demo.step("Desktop: Navigátor, funkcia „Objednávky odberateľov“", () -> {
            assertThat(desktop.navigatorTitle()).contains("Predaj");
            desktop.openFunction("Objednávky odberateľov");
            attach("navigator a formulár objednávok");
        });
        return this;
    }

    /** F11, order number, Ctrl+F11. Expects the order that the e-shop created. */
    public DesktopSteps findOrderFromShop(String expectedCustomer, String expectedProduct) {
        String orderId = ctx.get(Key.ORDER_ID, String.class);
        sk.demo.ui.core.Demo.step("Desktop: dopyt na objednávku " + orderId + " (F11, Ctrl+F11)", () -> {
            desktop.queryOrder(orderId);
            assertThat(desktop.message()).isEqualTo("Objednávka " + orderId + " načítaná.");
            assertThat(desktop.field("CUSTOMER")).contains(expectedCustomer);
            assertThat(desktop.field("STATUS")).isEqualTo("Vytvorená");
            assertThat(desktop.lineCount()).isEqualTo(1);
            assertThat(desktop.lineCell(0, 2)).isEqualTo(expectedProduct);
            assertThat(desktop.recordInfo()).isEqualTo("Záznam: 1/1");
            attach("objednávka načítaná");
        });
        return this;
    }

    public DesktopSteps unknownOrderShowsNoRecords(String orderId) {
        sk.demo.ui.core.Demo.step("Desktop: dopyt na neexistujúcu objednávku " + orderId, () -> {
            desktop.queryOrder(orderId);
            assertThat(desktop.message()).isEqualTo("FRM-40350: Dopyt nevrátil žiadne záznamy.");
            assertThat(desktop.recordInfo()).isEqualTo("Záznam: 0/0");
            assertThat(desktop.field("STATUS")).isEmpty();
            attach("žiadny záznam");
        });
        return this;
    }

    public DesktopSteps saveWithoutChangesIsRejected() {
        sk.demo.ui.core.Demo.step("Desktop: Uložiť bez zmien", () -> {
            desktop.save();
            assertThat(desktop.message()).isEqualTo("FRM-40401: Žiadne zmeny na uloženie.");
        });
        return this;
    }

    public DesktopSteps emptyQueryIsRejected() {
        sk.demo.ui.core.Demo.step("Desktop: dopyt s prázdnym číslom objednávky", () -> {
            desktop.enterQuery();
            desktop.executeQuery();
            assertThat(desktop.message()).isEqualTo("FRM-40202: Pole musí byť vyplnené.");
        });
        return this;
    }

    /** Warehouse from LOV, required date in the grid, "Údaje riadku" (release to logistics, carrier, transport), save. */
    public DesktopSteps releaseLineToLogistics(String warehouseFilter, LocalDate requiredDate, String carrierFilter) {
        sk.demo.ui.core.Demo.step("Desktop: sklad (LOV), požadovaný dátum " + requiredDate + ", riadok uvoľniť do logistiky, Uložiť", () -> {
            desktop.pickWarehouse(warehouseFilter);
            desktop.setRequiredDate(0, requiredDate);
            desktop.selectLine(0);
            desktop.fillLineDff("Áno", "1", String.valueOf(requiredDate.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)),
                    carrierFilter, "Rampa 3", "GND");
            attach("údaje riadku vyplnené");
            desktop.save();
            assertThat(desktop.message()).startsWith("FRM-40400: Transakcia dokončená");
            attach("uložené");
        });
        ctx.put(Key.REQUIRED_DATE, requiredDate);
        return this;
    }

    public DesktopSteps approveIsRefusedWithoutCertificate() {
        sk.demo.ui.core.Demo.step("Desktop: Schváliť bez záznamu o certifikácii je zamietnuté", () -> {
            desktop.approve();
            assertThat(desktop.message()).startsWith("FRM-40735").contains("záznam o certifikácii");
            assertThat(desktop.field("STATUS")).isEqualTo("Vytvorená");
            attach("schválenie zamietnuté");
        });
        return this;
    }

    public DesktopSteps approve() {
        String orderId = ctx.get(Key.ORDER_ID, String.class);
        sk.demo.ui.core.Demo.step("Desktop: Schváliť objednávku " + orderId, () -> {
            desktop.approve();
            assertThat(desktop.message()).isEqualTo("Objednávka " + orderId + " bola schválená.");
            assertThat(desktop.field("STATUS")).isEqualTo("Schválená");
            attach("objednávka schválená");
        });
        return this;
    }

    public DesktopSteps switchToLogistics() {
        sk.demo.ui.core.Demo.step("Desktop: zmeniť oprávnenie na „Logistika – Plánovanie“", () -> {
            desktop.changeResponsibility("Logistika");
            assertThat(desktop.navigatorTitle()).contains("Logistika");
            assertThat(desktop.message()).startsWith("Oprávnenie zmenené na: Logistika");
            attach("oprávnenie Logistika");
        });
        return this;
    }

    public DesktopSteps switchToSales() {
        sk.demo.ui.core.Demo.step("Desktop: zmeniť oprávnenie späť na „Predaj – Superpoužívateľ“", () -> {
            desktop.changeResponsibility("Predaj");
            assertThat(desktop.navigatorTitle()).contains("Predaj");
        });
        return this;
    }

    public DesktopSteps generatePlannedDeliveries(LocalDate from, LocalDate to) {
        return runRequest("Generuj plánované dodávky", "plánované", from, to, "GND");
    }

    public DesktopSteps generateSlots(LocalDate from, LocalDate to) {
        return runRequest("Generuj sloty", "sloty", from, to, null);
    }

    private DesktopSteps runRequest(String title, String programFilter, LocalDate from, LocalDate to, String transport) {
        sk.demo.ui.core.Demo.step("Desktop: požiadavka „" + title + "“ (" + from + " až " + to + ") a čakanie na dokončenie", () -> {
            desktop.openFunction("Požiadavky");
            int id = desktop.submitRequest(programFilter, from, to, transport);
            attach("požiadavka odoslaná");
            assertThat(desktop.waitForRequestPhase(id, "Dokončené", 60)).isEqualTo("Dokončené");
            assertThat(desktop.requestStatus(id)).isEqualTo("Normálne");
            attach("požiadavka dokončená");
        });
        return this;
    }

    /** After the web module scheduled the delivery, the order shows it under "Referenčné doklady". */
    public DesktopSteps orderShowsScheduledDelivery(String planId) {
        String orderId = ctx.get(Key.ORDER_ID, String.class);
        sk.demo.ui.core.Demo.step("Desktop: objednávka " + orderId + " ukazuje naplánovanú dodávku " + planId, () -> {
            desktop.openFunction("Objednávky odberateľov");
            desktop.queryOrder(orderId);
            String[][] refs = desktop.references();
            assertThat(java.util.Arrays.stream(refs).map(r -> String.join(" | ", r)))
                    .anyMatch(r -> r.contains(planId) && r.contains("naplánovaná"));
            attach("referenčné doklady");
        });
        return this;
    }


    private void attach(String name) {
        String file = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[^A-Za-z0-9]+", "_");
        Path png = desktop.screenshot(shotDir.resolve(file + ".png"));
        try (InputStream in = Files.newInputStream(png)) {
            Allure.addAttachment("desktop - " + name, "image/png", in, "png");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
