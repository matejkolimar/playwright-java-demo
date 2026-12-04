package sk.demo.forms;

import sk.demo.forms.FormsLook.Mode;
import sk.demo.shared.LogisticsDao;
import sk.demo.shared.Models.Request;

import javax.swing.*;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

import static sk.demo.forms.FormsLook.*;

/** "Požiadavky": the list of concurrent requests and the "Odoslať novú požiadavku" dialogs. */
class RequestsForm implements FormsApp.Form {
    private final FormsApp app;
    private final JInternalFrame win = new JInternalFrame("Požiadavky", true, true, true, true);
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"ID požiadavky", "Názov", "Fáza", "Stav", "Parametre"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    RequestsForm(FormsApp app) {
        this.app = app;
        win.setName("REQUESTS_FORM");
        win.putClientProperty("form", this);
        JPanel root = canvas(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JButton refresh = button("REQ.REFRESH", "Obnoviť údaje");
        JButton submit = button("REQ.SUBMIT", "Odoslať novú požiadavku...");
        JPanel top = canvas(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.add(refresh);
        top.add(button("REQ.FIND", "Nájsť požiadavky"));
        top.add(submit);
        root.add(top, BorderLayout.NORTH);

        table.setName("REQ.TABLE");
        table.getAccessibleContext().setAccessibleName("REQ.TABLE");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(90);
        table.getColumnModel().getColumn(1).setPreferredWidth(280);
        table.getColumnModel().getColumn(4).setPreferredWidth(260);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                String phase = String.valueOf(t.getValueAt(r, 2));
                if (!sel) comp.setBackground(!"Dokončené".equals(phase) && c >= 2 && c <= 3 ? new Color(0x66, 0xFF, 0x33) : GRID_BG);
                return comp;
            }
        });
        root.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = canvas(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bottom.add(button("REQ.HOLD", "Zadržať požiadavku"));
        bottom.add(button("REQ.DETAILS", "Zobraziť detaily"));
        bottom.add(button("REQ.CANCEL", "Zrušiť požiadavku"));
        root.add(bottom, BorderLayout.SOUTH);
        win.add(root);
        win.setBounds(40, 30, 900, 440);

        refresh.addActionListener(e -> refresh());
        submit.addActionListener(e -> submitDialog());
        win.addInternalFrameListener(new InternalFrameAdapter() {
            @Override public void internalFrameClosed(InternalFrameEvent e) { app.closeForm(win); }
        });
        refresh();
    }

    JInternalFrame window() { return win; }

    void refresh() {
        model.setRowCount(0);
        List<Request> rs = app.logistics.requests();
        for (Request r : rs) model.addRow(new Object[]{r.id(), r.program(), r.phase(), r.status(), r.params() == null ? "" : r.params().replace(";", ", ")});
        if (!rs.isEmpty()) table.setRowSelectionInterval(0, 0);
        app.record(rs.isEmpty() ? 0 : 1, rs.size());
        app.message("Údaje obnovené.");
    }

    @Override public void enterQuery() { app.message("FRM-41009: V tomto okne nie je dopyt dostupný."); }
    @Override public void executeQuery() { refresh(); }
    @Override public void save() { app.message("FRM-40401: Žiadne zmeny na uloženie."); }
    @Override public void clear() { app.message("FRM-41009: Táto funkcia nie je v tomto okne dostupná."); }

    // ---- submit dialog ----------------------------------------------------------------------------------------------

    private String program = "";
    private String params = "";

    private void submitDialog() {
        program = "";
        params = "";
        JDialog d = new JDialog(app.frame, "Odoslať požiadavku", Dialog.ModalityType.APPLICATION_MODAL);
        d.setName("SUBMIT");
        JTextField prog = field("SUBMIT.PROGRAM", 34, Mode.REQUIRED);
        prog.setEditable(false);
        JTextField par = field("SUBMIT.PARAMS", 34, Mode.READONLY);
        JButton progLov = button("SUBMIT.PROGRAM_LOV", "…");
        JButton parBtn = button("SUBMIT.PARAMS_BTN", "Parametre...");
        JButton ok = button("SUBMIT.OK", "Odoslať");
        JButton cancel = button("SUBMIT.CANCEL", "Zrušiť");
        JPanel p = canvas(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
        p.add(label("Názov"), gbc(0, 0));
        GridBagConstraints c = gbc(1, 0);
        c.anchor = GridBagConstraints.WEST;
        p.add(prog, c);
        c = gbc(2, 0);
        p.add(progLov, c);
        p.add(label("Parametre"), gbc(0, 1));
        c = gbc(1, 1);
        c.anchor = GridBagConstraints.WEST;
        p.add(par, c);
        p.add(parBtn, gbc(2, 1));
        JPanel btns = canvas(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        btns.add(ok);
        btns.add(cancel);
        d.setLayout(new BorderLayout());
        d.add(p, BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.pack();
        d.setLocationRelativeTo(app.frame);

        progLov.addActionListener(e -> {
            List<String[]> rows = LogisticsDao.PROGRAMS.stream().map(n -> new String[]{n, "Demo Custom"}).toList();
            String[] r = new LovDialog(d, "Zostavy", new String[]{"Názov", "Aplikácia"}, rows, "DEMO – %").choose();
            if (r != null) {
                program = r[0];
                params = "";
                prog.setText(program);
                par.setText("");
            }
        });
        parBtn.addActionListener(e -> {
            if (program.isEmpty()) {
                app.message("FRM-40202: Pole Názov musí byť vyplnené.");
                return;
            }
            String text = new ParamsDialog(d, program).ask();
            if (text != null) {
                params = text;
                par.setText(text.replace(";", ", "));
            }
        });
        cancel.addActionListener(e -> d.dispose());
        ok.addActionListener(e -> {
            if (program.isEmpty()) {
                app.message("FRM-40202: Pole Názov musí byť vyplnené.");
                return;
            }
            int id = app.logistics.submit(program, params);
            Thread t = new Thread(() -> app.logistics.run(id, 1200), "request-" + id);
            t.setDaemon(true);
            t.start();
            d.dispose();
            info("Požiadavka bola odoslaná. ID požiadavky = " + id);
            refresh();
            app.message("Požiadavka " + id + " odoslaná.");
        });
        d.setVisible(true);
    }

    private void info(String text) {
        JDialog d = new JDialog(app.frame, "Rozhodnutie", Dialog.ModalityType.APPLICATION_MODAL);
        d.setName("DECISION");
        JLabel l = new JLabel(text);
        l.setName("DECISION.MESSAGE");
        l.setBorder(BorderFactory.createEmptyBorder(16, 20, 10, 20));
        JButton ok = button("DECISION.OK", "OK");
        JPanel b = canvas(new FlowLayout(FlowLayout.CENTER));
        b.add(ok);
        d.setLayout(new BorderLayout());
        JPanel top = canvas(new BorderLayout());
        l.setForeground(Color.BLACK);
        top.add(l);
        d.add(top, BorderLayout.CENTER);
        d.add(b, BorderLayout.SOUTH);
        d.pack();
        d.setLocationRelativeTo(app.frame);
        ok.addActionListener(e -> d.dispose());
        d.getRootPane().setDefaultButton(ok);
        d.setVisible(true);
    }

    /** Parameters of a request program. Returns "from;to;transport" or null when cancelled. */
    private static class ParamsDialog extends JDialog {
        private String result;

        ParamsDialog(Window owner, String program) {
            super(owner, "Parametre", ModalityType.APPLICATION_MODAL);
            setName("PARAM");
            JTextField from = field("PARAM.DATE_FROM", 12, Mode.REQUIRED);
            JTextField to = field("PARAM.DATE_TO", 12, Mode.REQUIRED);
            JTextField transport = field("PARAM.TRANSPORT", 8, Mode.EDIT);
            transport.setEditable(false);
            JButton transportLov = button("PARAM.TRANSPORT_LOV", "…");
            from.setText(LocalDate.now().toString());
            to.setText(LocalDate.now().plusDays(30).toString());
            boolean planned = LogisticsDao.PROG_PLANNED.equals(program);
            JPanel p = canvas(new GridBagLayout());
            p.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
            addRow(p, 0, "Dátum realizácie od (RRRR-MM-DD)", from, null);
            addRow(p, 1, "Dátum realizácie do (RRRR-MM-DD)", to, null);
            if (planned) addRow(p, 2, "Typ prepravy", transport, transportLov);
            JButton ok = button("PARAM.OK", "OK");
            JButton cancel = button("PARAM.CANCEL", "Zrušiť");
            JPanel btns = canvas(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            btns.add(ok);
            btns.add(cancel);
            setLayout(new BorderLayout());
            add(p, BorderLayout.CENTER);
            add(btns, BorderLayout.SOUTH);
            pack();
            setLocationRelativeTo(owner);
            transportLov.addActionListener(e -> {
                String[] r = new LovDialog(this, "Typy prepravy", new String[]{"Kód", "Popis"}, LineDffDialog.TRANSPORTS, "").choose();
                if (r != null) transport.setText(r[0]);
            });
            cancel.addActionListener(e -> dispose());
            ok.addActionListener(e -> {
                try {
                    LocalDate.parse(from.getText().trim());
                    LocalDate.parse(to.getText().trim());
                } catch (java.time.format.DateTimeParseException ex) {
                    JOptionPane.showMessageDialog(this, "FRM-50026: Dátum musí mať tvar RRRR-MM-DD.");
                    return;
                }
                result = from.getText().trim() + ";" + to.getText().trim() + (planned ? ";" + transport.getText().trim() : "");
                dispose();
            });
        }

        private static void addRow(JPanel p, int y, String label, JComponent f, JButton lov) {
            p.add(label(label), gbc(0, y));
            GridBagConstraints c = gbc(1, y);
            c.anchor = GridBagConstraints.WEST;
            p.add(f, c);
            if (lov != null) p.add(lov, gbc(2, y));
        }

        String ask() {
            setVisible(true);
            return result;
        }
    }
}
