package sk.demo.ui.pages.modules;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.time.LocalDate;

/** Module "Plánovanie dodávok", tab Harmonogram dodávok: slot grid + list of requests still to schedule. */
public class SchedulePage {
    private final Page page;

    public SchedulePage(Page page) { this.page = page; }

    public SchedulePage openTab() {
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Harmonogram dodávok")).click();
        return this;
    }

    public SchedulePage showDay(LocalDate day) {
        page.getByLabel("Dátum").fill(day.toString());
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Vykonať")).click();
        return this;
    }

    public SchedulePage selectRequest(String planId) {
        page.getByLabel("Vybrať " + planId).check();
        return this;
    }

    /** Free slot button, e.g. "16:00". Clicking it assigns the selected request. */
    public void bookSlot(String time) {
        page.locator("button.free[data-slot='" + time + "']").click();
    }

    public Locator bookedSlot(String time) { return page.locator("td.booked[data-slot='" + time + "']"); }
    public Locator message() { return page.getByTestId("message"); }
    public Locator noSlots() { return page.getByTestId("no-slots"); }
    public Locator unscheduledRow(String planId) { return page.locator("#unscheduled tr[data-plan-id='" + planId + "']"); }

    public void openDetail(String planId) {
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName(planId).setExact(true)).click();
    }
}
