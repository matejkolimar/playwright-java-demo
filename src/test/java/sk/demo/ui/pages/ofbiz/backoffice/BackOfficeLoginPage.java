package sk.demo.ui.pages.ofbiz.backoffice;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.config.Config;

/**
 * Login form shared by all back-office apps (/ordermgr, /partymgr, ...).
 * Quirk: each app has its own session, logging into ordermgr does NOT log you into partymgr.
 */
public class BackOfficeLoginPage {
    private final Page page;
    private final Locator userName;
    private final Locator password;
    private final Locator loginButton;

    public BackOfficeLoginPage(Page page) {
        this.page = page;
        this.userName = page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("User Name").setExact(true));
        // accessible name of the password box is "Password Forgot Your Password" -> type selector is simpler and stable
        this.password = page.locator("input[type=password]");
        this.loginButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Login"));
    }

    /** @param app e.g. "ordermgr", "partymgr" */
    public BackOfficeLoginPage open(String app) {
        page.navigate(Config.ofbizUrl() + "/" + app + "/control/main");
        return this;
    }

    public void loginAs(String user, String pass) {
        userName.fill(user);
        password.fill(pass);
        loginButton.click();
    }

    public Locator loginButton() { return loginButton; }

    /**
     * Present only when logged in. Depends on the theme: on demo-stable it is a visible link,
     * the default local theme hides it in the user menu (avatar). So check "attached", not "visible".
     */
    public Locator logoutLink() {
        return page.locator("a[href*='/control/logout']").first();
    }
}
