package sk.demo.desktop;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;

/** Forms-like List of Values: modal window with a "Find" filter, a table and OK / Cancel. */
class LovDialog extends JDialog {
    private String[] selected;

    LovDialog(Frame owner, String title, List<String[]> rows) {
        super(owner, title, true);
        setName("LOV");
        DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Name"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        rows.forEach(model::addRow);
        JTable table = new JTable(model);
        table.setName("LOV.TABLE");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JTextField find = new JTextField(20);
        find.setName("LOV.FIND");
        find.addActionListener(e -> sorter.setRowFilter(find.getText().isBlank() ? null
                : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(find.getText()))));

        JButton ok = new JButton("OK");
        ok.setName("LOV.OK");
        ok.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r >= 0) {
                int m = table.convertRowIndexToModel(r);
                selected = new String[]{(String) model.getValueAt(m, 0), (String) model.getValueAt(m, 1)};
            }
            dispose();
        });
        JButton cancel = new JButton("Cancel");
        cancel.setName("LOV.CANCEL");
        cancel.addActionListener(e -> dispose());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Find:"));
        top.add(find);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(ok);
        buttons.add(cancel);

        getContentPane().add(top, BorderLayout.NORTH);
        getContentPane().add(new JScrollPane(table), BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(ok);
        setSize(420, 300);
        setLocationRelativeTo(owner);
    }

    /** @return [id, name] or null when cancelled */
    String[] choose() {
        setVisible(true);
        return selected;
    }
}
