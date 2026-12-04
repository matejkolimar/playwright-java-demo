package sk.demo.ui.steps;

import com.microsoft.playwright.Page;
import io.qameta.allure.Allure;
import sk.demo.ui.core.Demo;
import sk.demo.ui.core.ScenarioContext;
import sk.demo.ui.core.ScenarioContext.Key;
import sk.demo.ui.pages.modules.*;

import java.time.LocalDate;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Business steps in the two small web modules (certifications, delivery planning). Step names start with "Modul". */
public class ModuleSteps {
    private final Page page;
    private final ScenarioContext ctx;

    public ModuleSteps(Page page, ScenarioContext ctx) {
        this.page = page;
        this.ctx = ctx;
        Demo.registerFront("Modul", page::bringToFront);
    }

    public ModuleSteps addCertificationRecord(String scheme, String certNo, String region) {
        String orderId = ctx.get(Key.ORDER_ID, String.class);
        sk.demo.ui.core.Demo.step("Modul certifikácie: záznam o certifikácii pre objednávku " + orderId + ", riadok 1", () -> {
            CertDocumentsPage docs = new CertDocumentsPage(page).open().search(orderId);
            assertThat(docs.documentOrder()).hasText(orderId);
            assertThat(docs.documentStatus()).hasText("Vytvorená");
            assertThat(docs.records()).hasText("Nenašli sa žiadne výsledky.");
            docs.newRecord();
            new CertRecordFormPage(page).fill(scheme, certNo, region, "GND", 200).save();
            assertThat(docs.message()).hasText("Všetky zmeny v dokladoch boli úspešne uložené");
            assertThat(docs.records()).hasCount(1);
            assertThat(docs.records().first()).containsText(certNo);
        });
        return this;
    }

    /** Planned deliveries tab: the request run by the desktop app created a delivery for our order line. */
    public ModuleSteps plannedDeliveryExists(LocalDate from, LocalDate to) {
        String orderId = ctx.get(Key.ORDER_ID, String.class);
        sk.demo.ui.core.Demo.step("Modul plánovania: plánovaná dodávka pre objednávku " + orderId + " je v zozname (stav neplánovaná)", () -> {
            PlannedDeliveriesPage list = new PlannedDeliveriesPage(page).open().filter(from, to, orderId);
            assertThat(list.rowFor(orderId)).hasCount(1);
            assertThat(list.rowFor(orderId).locator(".state")).hasText("neplánovaná");
            String planId = list.rowFor(orderId).getAttribute("data-plan-id");
            ctx.put(Key.PLAN_ID, planId);
        });
        return this;
    }

    public ModuleSteps noSlotsGeneratedYet(LocalDate day) {
        sk.demo.ui.core.Demo.step("Modul plánovania: harmonogram na " + day + " ešte nemá sloty", () -> {
            SchedulePage s = new SchedulePage(page).openTab().showDay(day);
            assertThat(s.noSlots()).isVisible();
        });
        return this;
    }

    public ModuleSteps scheduleDelivery(LocalDate day, String time, String expectedCarrier) {
        String planId = ctx.get(Key.PLAN_ID, String.class);
        sk.demo.ui.core.Demo.step("Modul plánovania: dodávka " + planId + " do slotu " + day + " " + time, () -> {
            SchedulePage s = new SchedulePage(page).openTab().showDay(day);
            assertThat(s.noSlots()).not().isVisible();
            assertThat(s.unscheduledRow(planId)).isVisible();
            s.selectRequest(planId).bookSlot(time);
            assertThat(s.message()).hasText("Požiadavka TSM ID " + planId + " bola úspešne naplánovaná");
            assertThat(s.bookedSlot(time)).containsText(planId);
            s.openDetail(planId);
            DeliveryDetailPage d = new DeliveryDetailPage(page);
            assertThat(d.field("Stav")).hasText("naplánovaná");
            assertThat(d.field("Slot")).hasText(skDate(day) + " " + time);
            assertThat(d.field("Dopravca")).hasText(expectedCarrier);
        });
        ctx.put(Key.SLOT_DATE, day);
        ctx.put(Key.SLOT_TIME, time);
        return this;
    }

    private static String skDate(LocalDate d) {
        return d.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
    }
}
