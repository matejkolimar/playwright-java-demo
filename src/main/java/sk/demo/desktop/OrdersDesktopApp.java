package sk.demo.desktop;

import javax.swing.*;

/**
 * Entry point of the desktop stand-in.
 *   ./mvnw -q compile exec:java -Dexec.mainClass=sk.demo.desktop.OrdersDesktopApp
 * Needs local OFBiz running (scripts/start-ofbiz.sh), which also starts the Derby network server on :1527.
 */
public final class OrdersDesktopApp {
    private OrdersDesktopApp() {}

    public static OrderFormFrame createFrame(OrderRepository repo) {
        return new OrderFormFrame(repo, DerbyOrderRepository.setting("desktop.user", "admin") /* must be an existing OFBiz party: NOTE_DATA.NOTE_PARTY has a FK */);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> createFrame(DerbyOrderRepository.fromEnv()).setVisible(true));
    }
}
