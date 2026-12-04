package sk.demo.ui.pages.ofbiz.shop;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class OrderConfirmationPage {
    private static final Pattern ORDER_NBR = Pattern.compile("Order\\s+Nbr\\s+([A-Z]+\\d+)");
    private final Page page;

    public OrderConfirmationPage(Page page) { this.page = page; }

    public Locator heading() {
        return page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Order Confirmation"));
    }

    /**
     * Waits for the confirmation and reads the order number, e.g. WSCO10012.
     * The label "Order Nbr" and the number are in different elements and there is no id/testid,
     * so we wait with a web-first assertion on the page text and then parse it.
     */
    public String orderId() {
        assertThat(heading()).isVisible();
        Locator body = page.locator("body");
        assertThat(body).containsText(ORDER_NBR);
        Matcher m = ORDER_NBR.matcher(body.innerText());
        if (!m.find()) throw new AssertionError("Order number not found on the confirmation page");
        return m.group(1);
    }
}
