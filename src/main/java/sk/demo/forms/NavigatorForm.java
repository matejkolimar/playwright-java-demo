package sk.demo.forms;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;

/** The Navigator window: functions available for the current responsibility, double-click opens a form. */
class NavigatorForm {
    private static final Map<String, List<String>> FUNCTIONS = Map.of(
            FormsApp.RESP_SALES, List.of("Katalóg položiek", "Vyhľadať položku", "Objednávky odberateľov", "Zákazníci", "Zobraziť požiadavky",
                    "Zostavy", "Nastaviť", "Osobné profily"),
            FormsApp.RESP_LOGISTICS, List.of("Požiadavky", "Plánovanie dodávok", "Správa vozidiel", "Zostavy", "Nastaviť"));

    private final FormsApp app;
    private final JInternalFrame win = new JInternalFrame("", true, false, true, true);
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);

    NavigatorForm(FormsApp app) {
        this.app = app;
        win.setName("NAVIGATOR");
        list.setName("NAV.FUNCTIONS");
        list.getAccessibleContext().setAccessibleName("NAV.FUNCTIONS");
        list.setFont(FormsLook.FONT.deriveFont(13f));
        JTabbedPane tabs = new JTabbedPane();
        JPanel funcs = FormsLook.canvas(new BorderLayout(8, 8));
        funcs.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        funcs.add(new JScrollPane(list), BorderLayout.CENTER);
        JButton open = FormsLook.button("NAV.OPEN", "Otvoriť");
        JPanel south = FormsLook.canvas(new FlowLayout(FlowLayout.RIGHT));
        south.add(open);
        funcs.add(south, BorderLayout.SOUTH);
        tabs.addTab("Funkcie", funcs);
        tabs.addTab("Doklady", FormsLook.canvas(new BorderLayout()));
        tabs.addTab("Procesy", FormsLook.canvas(new BorderLayout()));
        win.add(tabs);
        win.setBounds(8, 8, 360, 520);
        open.addActionListener(e -> openSelected());
        list.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) openSelected(); }
        });
        app.desktop.add(win);
        refresh();
    }

    private void openSelected() {
        String f = list.getSelectedValue();
        if (f != null) app.open(f);
    }

    void refresh() {
        win.setTitle("Navigátor – " + app.responsibility);
        model.clear();
        FUNCTIONS.get(app.responsibility).forEach(model::addElement);
        list.setSelectedIndex(0);
    }

    void show() {
        win.setVisible(true);
        try {
            win.setIcon(false);
            win.setSelected(true);
        } catch (java.beans.PropertyVetoException ignored) {
            // stays as it is
        }
        win.toFront();
    }
}
