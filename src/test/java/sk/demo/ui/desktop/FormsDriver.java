package sk.demo.ui.desktop;

import org.assertj.swing.core.BasicRobot;
import org.assertj.swing.core.Robot;
import org.assertj.swing.data.TableCell;
import org.assertj.swing.edt.GuiActionRunner;
import org.assertj.swing.fixture.DialogFixture;
import org.assertj.swing.fixture.JTextComponentFixture;
import org.assertj.swing.fixture.FrameFixture;
import org.assertj.swing.timing.Pause;
import sk.demo.forms.FormsMain;
import sk.demo.shared.Db;
import sk.demo.ui.config.Config;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Driver for the Forms-like desktop application, built on AssertJ Swing. Same role as page objects on the web:
 * the only test class that knows component names ("ORDER.ORDER_NO", "BTN.APPROVE", ...).
 * For real Oracle Forms this class would be re-implemented on top of Java Access Bridge, SikuliX/OculiX or TestComplete;
 * the steps and scenarios above it would stay the same.
 */
public class FormsDriver implements AutoCloseable {
    private final Robot robot;
    private final FrameFixture window;
    private final java.awt.Frame frame;

    private FormsDriver(Robot robot, java.awt.Frame frame) {
        this.robot = robot;
        this.frame = frame;
        this.window = new FrameFixture(robot, (javax.swing.JFrame) frame);
        window.show(new java.awt.Dimension(1000, 700)); // plain show() would pack the window to the toolbar width
    }

    public static FormsDriver launch() {
        Robot robot = BasicRobot.robotWithNewAwtHierarchy(); // only windows created from now on are visible to the robot
        robot.settings().delayBetweenEvents(40);
        Db db = new Db(Config.get("desktop.jdbc.url"), Config.get("desktop.jdbc.user"), Config.get("desktop.jdbc.password"));
        javax.swing.JFrame f = GuiActionRunner.execute(() -> FormsMain.create(db).frame());
        return new FormsDriver(robot, f);
    }

    /** Raises the window (used when the test switches between the browser and this application). */
    public void toFront() {
        GuiActionRunner.execute(() -> {
            frame.toFront();
            frame.requestFocus();
        });
        // ASCII only: the title is "Aplikácie Demo – DEV" and wmctrl gets its arguments in the locale encoding
        sk.demo.ui.core.Demo.raiseByTitle("DEV");
    }

    // ---- main window -------------------------------------------------------------------------------------------

    public String message() { return window.label("STATUS_BAR.MESSAGE").text(); }
    public String recordInfo() { return window.label("STATUS_BAR.RECORD").text(); }
    public String navigatorTitle() { return GuiActionRunner.execute(() -> window.internalFrame("NAVIGATOR").target().getTitle()); }

    public void changeResponsibility(String lovFilter) {
        window.menuItemWithPath("Súbor", "Zmeniť oprávnenie...").click();
        pickFromLov(lovFilter);
    }

    public void openFunction(String name) {
        window.internalFrame("NAVIGATOR").moveToFront();
        window.list("NAV.FUNCTIONS").selectItem(name);
        window.button("NAV.OPEN").click();
    }

    // ---- orders form -------------------------------------------------------------------------------------------

    /** True when the window owns the keyboard. Without a window manager (plain Xvfb) it can lose it after a dialog closes. */
    private boolean hasKeyboard() {
        return GuiActionRunner.execute(() -> KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusedWindow() != null);
    }

    public void enterQuery() {
        if (hasKeyboard()) window.pressAndReleaseKeys(KeyEvent.VK_F11);
        else window.button("TOOLBAR.QUERY").click();
    }

    public void executeQuery() {
        // xfwm4 (window manager of the recording display) grabs Ctrl+F11 for "switch workspace", so the toolbar button is used there
        if (hasKeyboard() && !sk.demo.ui.core.Demo.enabled()) window.pressKey(KeyEvent.VK_CONTROL).pressAndReleaseKeys(KeyEvent.VK_F11).releaseKey(KeyEvent.VK_CONTROL);
        else window.button("TOOLBAR.EXECUTE").click();
    }

    public void queryOrder(String orderId) {
        enterQuery();
        type(window.textBox("ORDER.ORDER_NO"), orderId);
        executeQuery();
    }

    public String field(String item) { return window.textBox("ORDER." + item).text(); }
    public int lineCount() { return window.table("LINES.TABLE").rowCount(); }
    public String lineCell(int row, int col) { return window.table("LINES.TABLE").valueAt(TableCell.row(row).column(col)); }

    public void selectLine(int row) { window.table("LINES.TABLE").selectRows(row); }

    public void setRequiredDate(int row, LocalDate date) {
        window.table("LINES.TABLE").enterValue(TableCell.row(row).column(7), date.toString());
    }

    public void pickWarehouse(String filter) {
        window.button("ORDER.WAREHOUSE_LOV").click();
        pickFromLov(filter);
    }

    /** Opens "Údaje riadku..." (DFF) for the selected line and fills it. Carrier and transport type come from LOVs. */
    public void fillLineDff(String release, String priority, String week, String carrierFilter, String loading, String transportFilter) {
        window.button("BTN.LINE_DFF").click();
        DialogFixture dff = window.dialog("DFF");
        dff.comboBox("DFF.RELEASE").selectItem(release);
        type(dff.textBox("DFF.PRIORITY"), priority);
        type(dff.textBox("DFF.WEEK"), week);
        dff.button("DFF.CARRIER_LOV").click();
        pickFromLov(carrierFilter);
        type(dff.textBox("DFF.LOADING"), loading);
        dff.button("DFF.TRANSPORT_LOV").click();
        pickFromLov(transportFilter);
        dff.button("DFF.OK").click();
        dff.requireNotVisible();
    }

    public void save() {
        if (hasKeyboard()) window.pressKey(KeyEvent.VK_CONTROL).pressAndReleaseKeys(KeyEvent.VK_S).releaseKey(KeyEvent.VK_CONTROL);
        else window.button("TOOLBAR.SAVE").click();
    }

    public void approve() { window.button("BTN.APPROVE").click(); }

    /** Rows of the "Referenčné doklady" tab. */
    public String[][] references() {
        window.tabbedPane("ORDER.TABS").selectTab("Referenčné doklady");
        String[][] rows = window.table("REFS.TABLE").contents();
        return rows;
    }

    // ---- requests form -----------------------------------------------------------------------------------------

    /** Submits a request: program from the LOV, then the parameters dialog. Returns the request id. */
    public int submitRequest(String programFilter, LocalDate from, LocalDate to, String transportFilter) {
        window.button("REQ.SUBMIT").click();
        DialogFixture dlg = window.dialog("SUBMIT");
        dlg.button("SUBMIT.PROGRAM_LOV").click();
        pickFromLov(programFilter);
        dlg.button("SUBMIT.PARAMS_BTN").click();
        DialogFixture params = window.dialog("PARAM");
        type(params.textBox("PARAM.DATE_FROM"), from.toString());
        type(params.textBox("PARAM.DATE_TO"), to.toString());
        if (transportFilter != null) {
            params.button("PARAM.TRANSPORT_LOV").click();
            pickFromLov(transportFilter);
        }
        params.button("PARAM.OK").click();
        dlg.button("SUBMIT.OK").click();
        DialogFixture decision = window.dialog("DECISION");
        Matcher m = Pattern.compile("ID požiadavky = (\\d+)").matcher(decision.label("DECISION.MESSAGE").text());
        if (!m.find()) throw new IllegalStateException("No request id in: " + decision.label("DECISION.MESSAGE").text());
        decision.button("DECISION.OK").click();
        return Integer.parseInt(m.group(1));
    }

    /** "Obnoviť údaje" until the request reaches the wanted phase (like waiting for a concurrent request in Forms). */
    public String waitForRequestPhase(int id, String phase, int timeoutSeconds) {
        Pause.pause(new org.assertj.swing.timing.Condition("request " + id + " is " + phase) {
            @Override
            public boolean test() {
                window.button("REQ.REFRESH").click();
                return phase.equals(requestPhase(id));
            }
        }, org.assertj.swing.timing.Timeout.timeout(timeoutSeconds * 1000L));
        return requestPhase(id);
    }

    public String requestPhase(int id) {
        for (String[] row : window.table("REQ.TABLE").contents()) if (row[0].equals(String.valueOf(id))) return row[2];
        return null;
    }

    public String requestStatus(int id) {
        for (String[] row : window.table("REQ.TABLE").contents()) if (row[0].equals(String.valueOf(id))) return row[3];
        return null;
    }

    // ---- common -------------------------------------------------------------------------------------------------

    /**
     * Types like a user when the field can get the keyboard focus. Without a window manager (plain Xvfb in CI) a field
     * in a dialog opened from another dialog often does not get it, so the text is set directly in that case.
     */
    private void type(JTextComponentFixture field, String text) {
        GuiActionRunner.execute(() -> field.target().requestFocusInWindow());
        Pause.pause(150);
        boolean focused = GuiActionRunner.execute(() -> field.target().isFocusOwner());
        if (focused) field.deleteText().enterText(text);
        else GuiActionRunner.execute(() -> field.target().setText(text));
    }

    /** Types the filter into the LOV, presses Enter, requires exactly one row and confirms with OK. */
    private void pickFromLov(String filter) {
        DialogFixture lov = window.dialog("LOV");
        type(lov.textBox("LOV.FIND"), filter);
        lov.button("LOV.FIND_BTN").click();
        lov.table("LOV.TABLE").requireRowCount(1).selectRows(0);
        lov.button("LOV.OK").click();
        lov.requireNotVisible();
    }

    /** Paints the main window and all its open dialogs into a PNG (works on Xvfb, no screen capture needed). */
    public Path screenshot(Path file) {
        BufferedImage img = GuiActionRunner.execute(() -> {
            BufferedImage i = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = i.createGraphics();
            frame.paint(g);
            paintOwned(g, frame, frame.getLocationOnScreen());
            g.dispose();
            return i;
        });
        try {
            Files.createDirectories(file.getParent());
            ImageIO.write(img, "png", file.toFile());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return file;
    }

    private static void paintOwned(Graphics2D g, Window owner, Point origin) {
        for (Window w : owner.getOwnedWindows()) {
            if (!w.isShowing()) continue;
            Point p = w.getLocationOnScreen();
            Graphics2D gg = (Graphics2D) g.create(p.x - origin.x, p.y - origin.y, w.getWidth(), w.getHeight());
            w.paint(gg);
            gg.dispose();
            paintOwned(g, w, origin);
        }
    }

    @Override
    public void close() {
        window.cleanUp();
    }
}
