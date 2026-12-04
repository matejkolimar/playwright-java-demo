package sk.demo.forms;

import sk.demo.shared.Models.LineExt;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** "Riadky objednávky": descriptive flexfield dialog of a line (release to logistics, priority, carrier, transport type...). */
class LineDffDialog extends JDialog {
    static final List<String[]> CARRIERS = List.of(new String[]{"Dunaj Cargo s.r.o."}, new String[]{"Rýchla preprava s.r.o."},
            new String[]{"Severný Logistik a.s."});
    static final List<String[]> TRANSPORTS = List.of(new String[]{"GND", "Cestná preprava"}, new String[]{"RAIL", "Železničná preprava"},
            new String[]{"SHIP", "Vodná preprava"});

    private LineExt result;
    private final JComboBox<String> release = new JComboBox<>(new String[]{"", "Áno", "Nie"});
    private final JTextField priority = FormsLook.field("DFF.PRIORITY", 8, FormsLook.Mode.EDIT);
    private final JTextField week = FormsLook.field("DFF.WEEK", 8, FormsLook.Mode.EDIT);
    private final JTextField carrier = FormsLook.field("DFF.CARRIER", 26, FormsLook.Mode.EDIT);
    private final JTextField loading = FormsLook.field("DFF.LOADING", 22, FormsLook.Mode.EDIT);
    private final JTextField transport = FormsLook.field("DFF.TRANSPORT", 6, FormsLook.Mode.REQUIRED);
    private final JLabel transportDesc = new JLabel();

    LineDffDialog(Window owner, LineExt in) {
        super(owner, "Riadky objednávky", ModalityType.APPLICATION_MODAL);
        setName("DFF");
        release.setName("DFF.RELEASE");
        release.getAccessibleContext().setAccessibleName("DFF.RELEASE");
        release.setBackground(FormsLook.FIELD_REQ);
        release.setSelectedItem(in.release());
        priority.setText(in.priority());
        week.setText(in.week());
        carrier.setText(in.carrier());
        loading.setText(in.loading());
        transport.setText(in.transport());
        carrier.setEditable(false);
        transport.setEditable(false);
        describe();

        JPanel p = FormsLook.canvas(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
        row(p, 0, "Uvoľniť riadok do logistiky", release, null);
        row(p, 1, "Priorita riadka", priority, null);
        row(p, 2, "Kalendárny týždeň realizácie", week, null);
        JButton carrierLov = FormsLook.button("DFF.CARRIER_LOV", "…");
        row(p, 3, "Dopravca", carrier, carrierLov);
        row(p, 4, "Miesto nakládky", loading, null);
        JButton transportLov = FormsLook.button("DFF.TRANSPORT_LOV", "…");
        row(p, 5, "Typ prepravy", transport, transportLov);
        GridBagConstraints c = FormsLook.gbc(3, 5);
        c.anchor = GridBagConstraints.WEST;
        p.add(transportDesc, c);

        JButton ok = FormsLook.button("DFF.OK", "OK");
        JButton cancel = FormsLook.button("DFF.CANCEL", "Zrušiť");
        JButton clear = FormsLook.button("DFF.CLEAR", "Vymazať");
        JButton help = FormsLook.button("DFF.HELP", "Pomoc");
        JPanel btns = FormsLook.canvas(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        btns.add(ok);
        btns.add(cancel);
        btns.add(clear);
        btns.add(help);
        setLayout(new BorderLayout());
        add(p, BorderLayout.CENTER);
        add(btns, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);

        carrierLov.addActionListener(e -> {
            String[] r = new LovDialog(this, "Dopravcovia", new String[]{"Názov"}, CARRIERS, "").choose();
            if (r != null) carrier.setText(r[0]);
        });
        transportLov.addActionListener(e -> {
            String[] r = new LovDialog(this, "Typy prepravy", new String[]{"Kód", "Popis"}, TRANSPORTS, "").choose();
            if (r != null) {
                transport.setText(r[0]);
                describe();
            }
        });
        clear.addActionListener(e -> {
            release.setSelectedItem("");
            priority.setText("");
            week.setText("");
            carrier.setText("");
            loading.setText("");
            transport.setText("");
            describe();
        });
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> {
            result = new LineExt((String) release.getSelectedItem(), priority.getText().trim(), week.getText().trim(),
                    carrier.getText().trim(), transport.getText().trim(), loading.getText().trim());
            dispose();
        });
    }

    private void describe() {
        String d = TRANSPORTS.stream().filter(t -> t[0].equals(transport.getText())).map(t -> t[1]).findFirst().orElse("");
        transportDesc.setText(d);
    }

    private static void row(JPanel p, int y, String label, JComponent field, JButton lov) {
        p.add(FormsLook.label(label), FormsLook.gbc(0, y));
        GridBagConstraints c = FormsLook.gbc(1, y);
        c.anchor = GridBagConstraints.WEST;
        p.add(field, c);
        if (lov != null) {
            GridBagConstraints l = FormsLook.gbc(2, y);
            l.anchor = GridBagConstraints.WEST;
            lov.setBorder(BorderFactory.createEmptyBorder(1, 6, 1, 6));
            p.add(lov, l);
        }
    }

    LineExt ask() {
        setVisible(true);
        return result;
    }
}
