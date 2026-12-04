package sk.demo.ui.pages.ofbiz.shop;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import sk.demo.ui.config.Config;

public class ShopLoginPage {
    private final Page page;
    // getByRole with exact name: a hidden "forgot password" form on the same page also has an input named USERNAME
    private final Locator userName;
    private final Locator password;
    private final Locator loginButton;
    private final Locator welcome;

    public ShopLoginPage(Page page) {
        this.page = page;
        this.userName = page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("User Name").setExact(true));
        this.password = page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Password").setExact(true));
        this.loginButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Login"));
        this.welcome = page.getByText("Welcome ", new Page.GetByTextOptions().setExact(false)).first();
    }

    public ShopLoginPage open() {
        page.navigate(Config.ofbizUrl() + "/ecommerce/control/checkLogin/main");
        return this;
    }

    public void loginAs(String user, String pass) {
        userName.fill(user);
        password.fill(pass);
        loginButton.click();
    }

    public Locator welcomeMessage() { return welcome; }

    /** Error toast at the top of the page (no id, only text + bootstrap classes). */
    public Locator errorMessage() {
        return page.getByText("The Following Errors Occurred").locator("xpath=..");
    }
    public Locator loginButton() { return loginButton; }
}
