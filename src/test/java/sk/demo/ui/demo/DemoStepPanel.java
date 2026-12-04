package sk.demo.ui.demo;

import io.qameta.allure.listener.StepLifecycleListener;
import io.qameta.allure.listener.TestLifecycleListener;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import sk.demo.ui.core.Demo;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen-recording helper: a window with the running list of Allure steps ("what is the test doing now").
 * Registered as an Allure listener via META-INF/services, active only with -Ddemo.mode=true and a display.
 * Also adds the short pause after every step.
 */
public class DemoStepPanel implements StepLifecycleListener, TestLifecycleListener {
    private static final List<String> LINES = new ArrayList<>();
    private static String title = "";
    private static JFrame frame;
    private static JEditorPane view;
    private static int depth = 0;

    private static boolean active() {
        return Demo.enabled() && !GraphicsEnvironment.isHeadless();
    }

    /** Allure gives a step its name only after the listener saw it start, so the step wrapper tells the panel the real name. */
    public static synchronized void announce(String name) {
        if (!active() || LINES.isEmpty()) return;
        LINES.set(LINES.size() - 1, "<span style='color:#ffca28'>&#9654; " + esc(name) + "</span>");
        show();
    }

    @Override
    public synchronized void beforeTestStart(TestResult result) {
        if (!active()) return;
        LINES.clear();
        depth = 0;
        title = result.getName();
        show();
    }

    @Override
    public synchronized void beforeStepStart(StepResult step) {
        if (!active()) return;
        depth++;
        if (depth == 1) {
            Demo.front(step.getName());
            LINES.add("<span style='color:#ffca28'>&#9654; " + esc(step.getName()) + "</span>");
            show();
        }
    }

    @Override
    public void afterStepStop(StepResult step) {
        if (!active()) return;
        synchronized (this) {
            depth = Math.max(0, depth - 1);
            if (depth == 0 && !LINES.isEmpty()) {
                boolean ok = step.getStatus() == null || "passed".equalsIgnoreCase(step.getStatus().value());
                LINES.set(LINES.size() - 1, (ok
                        ? "<span style='color:#9ccc65'>&#10004; "
                        : "<span style='color:#ef5350'>&#10008; ") + esc(step.getName()) + "</span>");
                show();
            }
        }
        Demo.pauseAfterStep();
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static void show() {
        StringBuilder html = new StringBuilder("<html><body style='font-family:DejaVu Sans;font-size:14pt;color:#eceff1'>")
                .append("<div style='color:#4fc3f7;font-weight:bold;margin-bottom:6px'>").append(esc(title)).append("</div>");
        for (String l : LINES.subList(Math.max(0, LINES.size() - 6), LINES.size())) html.append("<div style='margin-bottom:4px'>").append(l).append("</div>");
        html.append("</body></html>");
        String text = html.toString();
        SwingUtilities.invokeLater(() -> {
            if (frame == null) {
                view = new JEditorPane("text/html", "");
                view.setEditable(false);
                view.setBackground(new Color(0x26, 0x32, 0x38));
                frame = new JFrame("Demo: priebeh testu");
                frame.setName("DEMO_STEP_PANEL");
                frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
                frame.add(new JScrollPane(view));
                frame.setSize(1920, 280);
                frame.setLocation(0, 800); // bottom strip of a 1920x1080 screen (scripts/record-demo.sh)
                frame.setFocusableWindowState(false); // never steals keyboard focus from the app under test
                frame.setVisible(true);
            }
            if (!frame.isVisible()) frame.setVisible(true); // the robot may have disposed it at the end of a desktop test
            view.setText(text);
        });
    }
}
