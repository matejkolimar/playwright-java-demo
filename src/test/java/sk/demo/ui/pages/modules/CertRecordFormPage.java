package sk.demo.ui.pages.modules;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/** Module "Certifikácie": form "Nový záznam o certifikácii". */
public class CertRecordFormPage {
    private final Page page;

    public CertRecordFormPage(Page page) { this.page = page; }

    public CertRecordFormPage fill(String scheme, String certNo, String region, String transportCode, int km) {
        page.getByLabel("Certifikačná línia").selectOption(scheme);
        page.getByLabel("Číslo certifikátu").fill(certNo);
        page.getByLabel("Krajina a región").fill(region);
        page.getByLabel("Typ prepravy").selectOption(transportCode);
        page.getByLabel("Vzdialenosť [km]").fill(String.valueOf(km));
        return this;
    }

    public void save() {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Uložiť")).click();
    }
}
