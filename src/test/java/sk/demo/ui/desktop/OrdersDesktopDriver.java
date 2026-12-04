package sk.demo.ui.desktop;

import org.assertj.swing.core.BasicRobot;
import org.assertj.swing.core.Robot;
import org.assertj.swing.edt.GuiActionRunner;
import org.assertj.swing.fixture.DialogFixture;
import org.assertj.swing.fixture.FrameFixture;
import sk.demo.desktop.DerbyOrderRepository;
import sk.demo.desktop.OrderFormFrame;
import sk.demo.desktop.OrdersDesktopApp;
import sk.demo.ui.config.Config;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Driver for the Forms-like desktop screen, built on AssertJ Swing.
 * Same role as page objects for the web: the only class that knows component names ("ORDER.ORDER_ID", ...).
 * For real Oracle Forms this class would be re-implemented on top of Java Access Bridge, SikuliX/OculiX or TestComplete;
 * steps and scenarios above it would stay the same.
 */
public class OrdersDesktopDriver implements AutoCloseable {
    private final Robot robot;
    private final FrameFixture window;
    private final OrderFormFrame frame;

    private OrdersDesktopDriver(Robot robot, OrderFormFrame frame) {
        this.robot = robot;
        this.frame = frame;
        this.window = new FrameFixture(robot, frame);
        window.show();
    }

    public static OrdersDesktopDriver launch() {
        Robot robot = BasicRobot.robotWithNewAwtHierarchy(); // only windows created from now on are visible to the robot
        robot.settings().delayBetweenEvents(30);
        DerbyOrderRepository repo = new DerbyOrderRepository(Config.get("desktop.jdbc.url"),
                Config.get("desktop.jdbc.user"), Config.get("desktop.jdbc.password"));
        OrderFormFrame frame = GuiActionRunner.execute(() -> OrdersDesktopApp.createFrame(repo));
        return new OrdersDesktopDriver(robot, frame);
    }

    public void queryOrder(String orderId) {
        window.textBox("ORDER.ORDER_ID").deleteText().enterText(orderId);
        window.pressAndReleaseKeys(KeyEvent.VK_F8); // Execute Query, like in Forms
    }

    public String field(String item) {
        return window.textBox("ORDER." + item).text();
    }

    public String message() {
        return window.label("STATUS_BAR.MESSAGE").text();
    }

    public String recordInfo() {
        return window.label("STATUS_BAR.RECORD").text();
    }

    /** Opens the List of Values, filters it and picks the first matching row. */
    public void pickWarehouse(String filter) {
        window.button("ORDER.WAREHOUSE_LOV").click();
        DialogFixture lov = window.dialog("LOV");
        lov.textBox("LOV.FIND").enterText(filter).pressAndReleaseKeys(KeyEvent.VK_ENTER);
        lov.table("LOV.TABLE").requireRowCount(1).selectRows(0);
        lov.button("LOV.OK").click();
        lov.requireNotVisible();
        window.focus(); // without a window manager (Xvfb) the frame is not re-activated automatically
    }

    public void setDeliveryDate(LocalDate date) {
        window.textBox("ORDER.DELIVERY_DATE").deleteText().enterText(date.toString());
    }

    /**
     * Robot typing goes through the keyboard layout, so characters like "á" or "ž" cannot be typed on a US layout.
     * For text with diacritics we set the value directly (still on the EDT, still fires document events).
     */
    public void setNote(String text) {
        window.textBox("ORDER.NOTE").setText(text);
    }

    public void save() {
        window.button("TOOLBAR.SAVE").click();
    }

    /** Paints the window into a PNG. Works on Xvfb too (no screen capture needed). */
    public Path screenshot(Path file) {
        BufferedImage img = GuiActionRunner.execute(() -> {
            BufferedImage i = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = i.createGraphics();
            frame.paint(g);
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

    @Override
    public void close() {
        window.cleanUp();
    }
}
