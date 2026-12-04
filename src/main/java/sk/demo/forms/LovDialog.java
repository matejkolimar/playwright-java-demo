package sk.demo.forms;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.List;

/** "List of Values" popup: a filter field ("Nájsť"), a table and OK / Zrušiť. Forms' LOV in plain Swing. */
class LovDialog extends JDialog {
    private String[] chosen;
    private final JTextField find = FormsLook.field("LOV.FIND", 30, FormsLook.Mode.EDIT);
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;

    LovDialog(Window owner, String title, String[] columns, List<String[]> rows, String initialFilter) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setName("LOV");
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        rows.forEach(model::addRow);
        table = new JTable(model);
        table.setName("LOV.TABLE");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        FormsLook.styleTable(table);
        table.setBackground(Color.WHITE);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JPanel top = FormsLook.canvas(new FlowLayout(FlowLayout.LEFT, 6, 6));
        top.add(FormsLook.label("Nájsť"));
        find.setText(initialFilter == null ? "" : initialFilter);
        top.add(find);
        JButton findBtn = FormsLook.button("LOV.FIND_BTN", "Nájsť");
        top.add(findBtn);

        JButton ok = FormsLook.button("LOV.OK", "OK");
        JButton cancel = FormsLook.button("LOV.CANCEL", "Zrušiť");
        JPanel bottom = FormsLook.canvas(new FlowLayout(FlowLayout.CENTER, 10, 8));
        bottom.add(ok);
        bottom.add(cancel);

        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        setSize(560, 330);
        setLocationRelativeTo(owner);

        Runnable apply = () -> {
            String f = find.getText().replace("%", "").trim();
            sorter.setRowFilter(f.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(f)));
            if (table.getRowCount() > 0) table.setRowSelectionInterval(0, 0);
        };
        findBtn.addActionListener(e -> apply.run());
        find.addActionListener(e -> apply.run());
        ok.addActionListener(e -> accept());
        cancel.addActionListener(e -> dispose());
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) accept(); }
        });
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().setDefaultButton(ok);
        apply.run();
    }

    private void accept() {
        int r = table.getSelectedRow();
        if (r >= 0) {
            int m = table.convertRowIndexToModel(r);
            chosen = new String[table.getModel().getColumnCount()];
            for (int i = 0; i < chosen.length; i++) chosen[i] = String.valueOf(table.getModel().getValueAt(m, i));
        }
        dispose();
    }

    String[] choose() {
        setVisible(true);
        return chosen;
    }
}
