package sk.demo.ui.steps;

import io.qameta.allure.Allure;
import sk.demo.ui.config.Config;
import sk.demo.ui.core.ScenarioContext;
import sk.demo.ui.desktop.OrdersDesktopDriver;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Business steps on the Forms-like desktop screen. */
public class DesktopSteps {
    private final OrdersDesktopDriver desktop;
    private final ScenarioContext ctx;
    private final Path shotDir;

    public DesktopSteps(OrdersDesktopDriver desktop, ScenarioContext ctx, String testName) {
        this.desktop = desktop;
        this.ctx = ctx;
        this.shotDir = Paths.get(Config.get("artifacts.dir"), "desktop", testName);
    }

    public DesktopSteps orderFromShopIsVisible(String expectedCustomerId) {
        String orderId = ctx.get(ScenarioContext.Key.ORDER_ID, String.class);
        Allure.step("Desktop: dopyt na objednávku " + orderId + " (F8)", () -> {
            desktop.queryOrder(orderId);
            assertThat(desktop.message()).isEqualTo("Order " + orderId + " retrieved.");
            assertThat(desktop.recordInfo()).isEqualTo("Record: 1/1");
            assertThat(desktop.field("STATUS")).isEqualTo("Created");
            assertThat(desktop.field("CUSTOMER")).contains(expectedCustomerId);
            attach("desktop - objednávka načítaná");
        });
        return this;
    }

    public DesktopSteps dispatch(String warehouseFilter, LocalDate deliveryDate, String note) {
        Allure.step("Desktop: sklad cez LOV, dátum doručenia " + deliveryDate + ", poznámka, Save", () -> {
            desktop.pickWarehouse(warehouseFilter);
            desktop.setDeliveryDate(deliveryDate);
            desktop.setNote(note);
            attach("desktop - pred uložením");
            desktop.save();
            assertThat(desktop.message()).startsWith("FRM-40400: Transaction complete");
            attach("desktop - uložené");
        });
        return this;
    }

    public DesktopSteps unknownOrderShowsNoRecords(String orderId) {
        Allure.step("Desktop: dopyt na neexistujúcu objednávku " + orderId, () -> {
            desktop.queryOrder(orderId);
            assertThat(desktop.message()).isEqualTo("FRM-40350: Query caused no records to be retrieved.");
            assertThat(desktop.recordInfo()).isEqualTo("Record: 0/0");
            assertThat(desktop.field("STATUS")).isEmpty();
            attach("desktop - žiadny záznam");
        });
        return this;
    }

    public DesktopSteps saveWithoutQueryIsRejected() {
        Allure.step("Desktop: Save bez načítaného záznamu", () -> {
            desktop.save();
            assertThat(desktop.message()).isEqualTo("FRM-40401: No changes to save.");
        });
        return this;
    }

    private void attach(String name) {
        String file = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")            // "uložené" -> "ulozene"
                .replaceAll("[^A-Za-z0-9]+", "_");
        Path png = desktop.screenshot(shotDir.resolve(file + ".png"));
        try (InputStream in = Files.newInputStream(png)) {
            Allure.addAttachment(name, "image/png", in, "png");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
