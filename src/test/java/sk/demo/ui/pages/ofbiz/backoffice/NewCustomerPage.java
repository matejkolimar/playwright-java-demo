package sk.demo.ui.pages.ofbiz.backoffice;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.config.Config;
import sk.demo.ui.data.CustomerData;

/**
 * Party Manager > Create Customer.
 * Labels repeat on this form ("Phone Number", "Country Code" x4, "Password" x2), so for those we use the
 * stable form field name (name="USER_...") scoped to the form. Unique labels use getByRole.
 */
public class NewCustomerPage {
    private final Page page;
    private final Locator form;

    public NewCustomerPage(Page page) {
        this.page = page;
        this.form = page.locator("form[name=NewUser]");
    }

    public NewCustomerPage open() {
        page.navigate(Config.ofbizUrl() + "/partymgr/control/NewCustomer");
        return this;
    }

    private Locator textbox(String label) {
        return form.getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName(label).setExact(true));
    }

    private Locator field(String name) {
        return form.locator("[name=" + name + "]");
    }

    public NewCustomerPage fill(CustomerData c) {
        textbox("First name").fill(c.firstName());
        textbox("Last name").fill(c.lastName());
        textbox("Address 1").fill(c.address());
        textbox("City").fill(c.city());
        field("USER_POSTAL_CODE").fill(c.postalCode());
        form.getByRole(AriaRole.COMBOBOX, new Locator.GetByRoleOptions().setName("Country").setExact(true)).selectOption(c.countryGeoId());
        field("USER_EMAIL").fill(c.email());
        field("USERNAME").fill(c.username());
        field("PASSWORD").fill(c.password());
        field("CONFIRM_PASSWORD").fill(c.password());
        field("PRODUCT_STORE_ID").selectOption("9000"); // OFBiz E-Commerce Store
        return this;
    }

    /** "Save" is a javascript: link that submits the form; wait for the POST to finish. */
    public void save() {
        page.waitForResponse(r -> r.request().method().equals("POST") && r.url().contains("/partymgr/control/"),
                () -> form.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Save").setExact(true)).click());
        // after the POST OFBiz redirects to the new party's profile. Wait for it, otherwise the next
        // navigation races the redirect ("navigation interrupted"), seen on the fast local instance.
        page.waitForURL(java.util.regex.Pattern.compile("/partymgr/control/viewprofile\\?partyId="));
    }
}
