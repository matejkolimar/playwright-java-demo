package sk.demo.forms;

import sk.demo.shared.Db;
import sk.demo.shared.LogisticsDao;
import sk.demo.shared.OrderDao;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * Main window of the Forms stand-in: menu bar, toolbar, MDI desktop with internal windows, status bar with FRM messages.
 * It looks and behaves like a (very small) Oracle E-Business Suite Forms session: Navigator, forms opened from it,
 * switching responsibilities, enter-query / execute-query, LOVs, concurrent requests.
 * It is NOT Oracle Forms. See docs/architektura.md for what this proves and what it does not.
 */
public class FormsApp {
    static final String RESP_SALES = "Predaj – Superpoužívateľ";
    static final String RESP_LOGISTICS = "Logistika – Plánovanie";
    static final List<String[]> RESPONSIBILITIES = List.of(new String[]{RESP_SALES}, new String[]{RESP_LOGISTICS});

    /** Implemented by every form window; the toolbar and menu talk to the active one. */
    interface Form {
        void enterQuery();
        void executeQuery();
        void save();
        void clear();
    }

    final OrderDao orders;
    final LogisticsDao logistics;
    final String user;
    final JFrame frame = new JFrame("Aplikácie Demo – DEV");
    final JDesktopPane desktop = new JDesktopPane();
    private final JLabel message = new JLabel(" ");
    private final JLabel record = new JLabel("Záznam: 1/1");
    String responsibility = RESP_SALES;
    private NavigatorForm navigator;

    public FormsApp(Db db, String user) {
        FormsLook.install();
        db.ensureSchema();
        this.orders = new OrderDao(db);
        this.logistics = new LogisticsDao(db);
        this.user = user;
        build();
    }

    public JFrame frame() { return frame; }

    private void build() {
        frame.setName("FORMS_MAIN");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(1000, 700);
        desktop.setBackground(new Color(0x8A, 0x97, 0xAA));
        frame.setJMenuBar(menuBar());
        frame.add(toolbar(), BorderLayout.NORTH);
        frame.add(desktop, BorderLayout.CENTER);
        frame.add(statusBar(), BorderLayout.SOUTH);
        navigator = new NavigatorForm(this);
        // an internal frame can only be selected when it is showing, so do it when the window opens
        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowOpened(java.awt.event.WindowEvent e) { navigator.show(); }
        });
        message("Pripravené.");
    }

    private JMenuBar menuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("Súbor");
        file.setName("MENU.FILE");
        JMenuItem change = new JMenuItem("Zmeniť oprávnenie...");
        change.setName("MENU.CHANGE_RESPONSIBILITY");
        change.addActionListener(e -> changeResponsibility());
        JMenuItem exit = new JMenuItem("Koniec");
        exit.addActionListener(e -> frame.dispose());
        file.add(change);
        file.addSeparator();
        file.add(exit);

        JMenu edit = new JMenu("Upraviť");
        JMenuItem clear = new JMenuItem("Vymazať formulár");
        clear.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F7, 0));
        clear.addActionListener(e -> withForm(Form::clear));
        edit.add(clear);

        JMenu query = new JMenu("Dopyt");
        JMenuItem enter = new JMenuItem("Zadať");
        enter.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0));
        enter.addActionListener(e -> withForm(Form::enterQuery));
        JMenuItem exec = new JMenuItem("Vykonať");
        exec.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F11, KeyEvent.CTRL_DOWN_MASK));
        exec.addActionListener(e -> withForm(Form::executeQuery));
        query.add(enter);
        query.add(exec);

        JMenu actions = new JMenu("Akcie");
        JMenuItem save = new JMenuItem("Uložiť");
        save.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, KeyEvent.CTRL_DOWN_MASK));
        save.addActionListener(e -> withForm(Form::save));
        actions.add(save);

        JMenu window = new JMenu("Okno");
        JMenuItem nav = new JMenuItem("Navigátor");
        nav.addActionListener(e -> navigator.show());
        window.add(nav);
        JMenu help = new JMenu("Pomoc");
        JMenuItem about = new JMenuItem("O aplikácii");
        about.addActionListener(e -> message("Ukážková aplikácia. Nie sú to Oracle Forms."));
        help.add(about);
        for (JMenu m : new JMenu[]{file, edit, query, actions, window, help}) bar.add(m);
        return bar;
    }

    private JToolBar toolbar() {
        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.add(tool("TOOLBAR.QUERY", "Zadať dopyt (F11)", Form::enterQuery));
        tb.add(tool("TOOLBAR.EXECUTE", "Vykonať dopyt (Ctrl+F11)", Form::executeQuery));
        tb.add(tool("TOOLBAR.SAVE", "Uložiť (Ctrl+S)", Form::save));
        tb.add(tool("TOOLBAR.CLEAR", "Vymazať (F7)", Form::clear));
        return tb;
    }

    private JButton tool(String name, String text, java.util.function.Consumer<Form> action) {
        JButton b = new JButton(text);
        b.setName(name);
        b.getAccessibleContext().setAccessibleName(name);
        b.setFocusable(false);
        b.addActionListener(e -> withForm(action));
        return b;
    }

    private JComponent statusBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(FormsLook.bevel());
        message.setName("STATUS_BAR.MESSAGE");
        message.getAccessibleContext().setAccessibleName("STATUS_BAR.MESSAGE");
        record.setName("STATUS_BAR.RECORD");
        record.getAccessibleContext().setAccessibleName("STATUS_BAR.RECORD");
        message.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        record.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
        JLabel osc = new JLabel("<OSC>");
        osc.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.add(osc);
        right.add(record);
        p.add(message, BorderLayout.CENTER);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    void message(String text) {
        message.setText(text);
    }

    void record(int current, int total) {
        record.setText("Záznam: " + current + "/" + total);
    }

    private void withForm(java.util.function.Consumer<Form> action) {
        JInternalFrame f = desktop.getSelectedFrame();
        // the Navigator is not a form: the toolbar then acts on the form window that was used last
        if ((f == null || f.getClientProperty("form") == null) && lastForm != null && !lastForm.isClosed()) f = lastForm;
        Object form = f == null ? null : f.getClientProperty("form");
        if (form instanceof Form fm) action.accept(fm);
        else message("FRM-41009: Táto funkcia nie je v aktuálnom okne dostupná.");
    }

    /** Opens (or raises) the form behind a Navigator function. */
    void open(String function) {
        switch (function) {
            case "Objednávky odberateľov" -> openForm("orders", () -> new OrdersForm(this).window());
            case "Požiadavky", "Zobraziť požiadavky" -> openForm("requests", () -> new RequestsForm(this).window());
            default -> message("FRM-41001: Funkcia „" + function + "“ nie je súčasťou ukážky.");
        }
    }

    private JInternalFrame lastForm;
    private final java.util.Map<String, JInternalFrame> open = new java.util.HashMap<>();

    private void openForm(String key, java.util.function.Supplier<JInternalFrame> factory) {
        JInternalFrame f = open.get(key);
        if (f == null || f.isClosed()) {
            f = factory.get();
            open.put(key, f);
            JInternalFrame created = f;
            f.addInternalFrameListener(new javax.swing.event.InternalFrameAdapter() {
                @Override public void internalFrameActivated(javax.swing.event.InternalFrameEvent e) { lastForm = created; }
            });
            desktop.add(f);
            f.setVisible(true);
        }
        try {
            f.setIcon(false);
            f.setSelected(true);
        } catch (java.beans.PropertyVetoException ignored) {
            // window stays where it is
        }
        f.toFront();
        lastForm = f;
        // the keyboard focus still sits in the Navigator list, which would re-select the Navigator window
        JInternalFrame target = f;
        SwingUtilities.invokeLater(() -> {
            Component first = target.getFocusTraversalPolicy().getFirstComponent(target.getContentPane());
            if (first != null) first.requestFocusInWindow();
            else target.requestFocusInWindow();
        });
        message("Pripravené.");
    }

    void changeResponsibility() {
        String[] r = new LovDialog(frame, "Oprávnenia", new String[]{"Názov"}, RESPONSIBILITIES, "").choose();
        if (r == null) return;
        responsibility = r[0];
        lastForm = null;
        for (JInternalFrame f : open.values()) f.dispose();   // Forms closes the open windows when the responsibility changes
        open.clear();
        navigator.refresh();
        navigator.show();
        message("Oprávnenie zmenené na: " + responsibility);
    }

    void closeForm(JInternalFrame f) {
        open.values().remove(f);
    }
}
