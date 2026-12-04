package sk.demo.forms;

import sk.demo.forms.FormsLook.Mode;
import sk.demo.shared.Models.*;
import sk.demo.shared.OrderDao;

import javax.swing.*;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

import static sk.demo.forms.FormsLook.*;

/**
 * "Objednávky odberateľov": header block + multi-record lines block (master-detail), tabs, buttons, DFF dialog.
 * Reads and writes the OFBiz sales order directly in the database. F11 enter query, Ctrl+F11 execute, Ctrl+S save.
 */
class OrdersForm implements FormsApp.Form {
    private final FormsApp app;
    private final JInternalFrame win = new JInternalFrame("Objednávky odberateľov", true, true, true, true);
    private final JTextField org = field("ORDER.ORG", 22, Mode.READONLY);
    private final JTextField orderNo = field("ORDER.ORDER_NO", 18, Mode.READONLY);
    private final JTextField customer = field("ORDER.CUSTOMER", 22, Mode.READONLY);
    private final JTextField warehouse = field("ORDER.WAREHOUSE", 22, Mode.READONLY);
    private final JButton warehouseLov = button("ORDER.WAREHOUSE_LOV", "…");
    private final JTextField status = field("ORDER.STATUS", 18, Mode.READONLY);
    private final JTextField description = field("ORDER.DESCRIPTION", 54, Mode.EDIT);
    private final JTextField date = field("ORDER.DATE", 14, Mode.READONLY);
    private final JTextField type = field("ORDER.TYPE", 22, Mode.READONLY);
    private final JTextField currency = field("ORDER.CURRENCY", 5, Mode.READONLY);
    private final JTextField total = field("ORDER.TOTAL", 12, Mode.READONLY);
    private final JTextField item = field("LINE.ITEM", 12, Mode.READONLY);
    private final JTextField itemDesc = field("LINE.ITEM_DESC", 40, Mode.READONLY);
    private final JButton dffBtn = button("BTN.LINE_DFF", "Údaje riadku...");
    private final JButton approveBtn = button("BTN.APPROVE", "Schváliť...");

    private final LinesModel lines = new LinesModel();
    private final JTable table = new JTable(lines);
    private final DefaultTableModel refsModel = new DefaultTableModel(new String[]{"Typ dokladu", "Číslo", "Stav / popis"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    private OrderHeader current;
    private String facilityId;
    private boolean dirty;
    private boolean queryMode;

    OrdersForm(FormsApp app) {
        this.app = app;
        win.setName("ORDERS_FORM");
        win.putClientProperty("form", this);
        org.setText("Demo Trade s.r.o.");
        type.setText("Odberateľská objednávka");
        build();
        clear();
        win.addInternalFrameListener(new InternalFrameAdapter() {
            @Override public void internalFrameClosed(InternalFrameEvent e) { app.closeForm(win); }
        });
    }

    JInternalFrame window() { return win; }

    private void build() {
        JPanel root = canvas(new BorderLayout(0, 6));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel head = canvas(new GridBagLayout());
        put(head, 0, 0, "Organizácia", org);
        put(head, 0, 1, "Číslo objednávky", orderNo);
        put(head, 0, 2, "Odberateľ", customer);
        GridBagConstraints c = gbc(0, 3);
        head.add(label("Sklad dodania"), c);
        JPanel wh = canvas(new FlowLayout(FlowLayout.LEFT, 4, 0));
        wh.add(warehouse);
        warehouseLov.setBorder(BorderFactory.createEmptyBorder(1, 6, 1, 6));
        wh.add(warehouseLov);
        c = gbc(1, 3);
        c.anchor = GridBagConstraints.WEST;
        head.add(wh, c);
        put(head, 0, 4, "Stav", status);
        head.add(label("Popis"), gbc(0, 5));
        c = gbc(1, 5);
        c.gridwidth = 3;
        c.anchor = GridBagConstraints.WEST;
        head.add(description, c);
        put(head, 2, 0, "Dátum objednávky", date);
        put(head, 2, 1, "Typ", type);
        put(head, 2, 2, "Mena", currency);
        put(head, 2, 3, "Celkom", total);
        root.add(head, BorderLayout.NORTH);

        table.setName("LINES.TABLE");
        table.getAccessibleContext().setAccessibleName("LINES.TABLE");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(30);
        table.getColumnModel().getColumn(3).setPreferredWidth(170);
        table.getSelectionModel().addListSelectionListener(e -> showItem());
        JScrollPane gridScroll = new JScrollPane(table);

        JTable refs = new JTable(refsModel);
        refs.setName("REFS.TABLE");
        styleTable(refs);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setName("ORDER.TABS");
        tabs.addTab("Riadky", wrap(gridScroll));
        tabs.addTab("Cenová referencia", wrap(new JLabel("  (nie je súčasťou ukážky)")));
        tabs.addTab("Referenčné doklady", wrap(new JScrollPane(refs)));
        tabs.addTab("Viac", wrap(new JLabel("  (nie je súčasťou ukážky)")));
        root.add(tabs, BorderLayout.CENTER);

        JPanel south = canvas(new BorderLayout(0, 6));
        JPanel itemRow = canvas(new FlowLayout(FlowLayout.LEFT, 6, 0));
        itemRow.add(label("Položka"));
        itemRow.add(item);
        itemRow.add(itemDesc);
        JPanel btns = canvas(new FlowLayout(FlowLayout.CENTER, 8, 0));
        JButton catalog = button("BTN.CATALOG", "Katalóg...");
        JButton terms = button("BTN.TERMS", "Podmienky");
        btns.add(catalog);
        btns.add(terms);
        btns.add(dffBtn);
        btns.add(approveBtn);
        south.add(itemRow, BorderLayout.NORTH);
        south.add(btns, BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);
        win.add(root);
        win.setBounds(24, 14, 940, 560);

        warehouseLov.addActionListener(e -> pickWarehouse());
        warehouse.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0), "lov");
        dffBtn.addActionListener(e -> editLineDff());
        approveBtn.addActionListener(e -> approve());
        catalog.addActionListener(e -> app.message("FRM-41001: Funkcia „Katalóg“ nie je súčasťou ukážky."));
        terms.addActionListener(e -> showTerms());
    }

    private static JPanel wrap(JComponent c) {
        JPanel p = canvas(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    private static void put(JPanel p, int x, int y, String label, JComponent f) {
        p.add(label(label), gbc(x, y));
        GridBagConstraints c = gbc(x + 1, y);
        c.anchor = GridBagConstraints.WEST;
        p.add(f, c);
    }

    // ---- Forms operations -------------------------------------------------------------------------------------

    @Override
    public void clear() {
        current = null;
        facilityId = null;
        dirty = false;
        queryMode = false;
        for (JTextField f : List.of(orderNo, customer, warehouse, status, description, date, currency, total, item, itemDesc)) f.setText("");
        setMode(orderNo, Mode.READONLY);
        lines.set(List.of());
        refsModel.setRowCount(0);
        warehouseLov.setEnabled(false);
        dffBtn.setEnabled(false);
        approveBtn.setEnabled(false);
        app.record(1, 1);
        app.message("Pripravené. Stlačte F11 a zadajte číslo objednávky.");
    }

    @Override
    public void enterQuery() {
        clear();
        queryMode = true;
        setMode(orderNo, Mode.REQUIRED);
        orderNo.requestFocusInWindow();
        app.message("Zadajte dopyt; stlačte Ctrl+F11 na vykonanie, F4 na ukončenie");
    }

    @Override
    public void executeQuery() {
        if (!queryMode) {
            app.message("FRM-40353: Najprv zadajte dopyt (F11).");
            return;
        }
        String no = orderNo.getText().trim();
        if (no.isEmpty()) {
            app.message("FRM-40202: Pole musí byť vyplnené.");
            return;
        }
        try {
            Optional<OrderHeader> h = app.orders.findOrder(no);
            if (h.isEmpty()) {
                app.message("FRM-40350: Dopyt nevrátil žiadne záznamy.");
                app.record(0, 0);
                return;
            }
            load(h.get());
            app.message("Objednávka " + no + " načítaná.");
        } catch (RuntimeException e) {
            app.message("FRM-40505: Chyba ORACLE: dopyt sa nedá vykonať. " + e.getMessage());
        }
    }

    private void load(OrderHeader h) {
        current = h;
        queryMode = false;
        dirty = false;
        facilityId = h.facilityId();
        orderNo.setText(h.orderId());
        setMode(orderNo, Mode.READONLY);
        customer.setText(h.customer());
        warehouse.setText(h.facilityName() == null ? "" : h.facilityName());
        status.setText(h.status());
        date.setText(String.valueOf(h.orderDate()));
        currency.setText(h.currency());
        boolean editable = "ORDER_CREATED".equals(h.statusId());
        lines.set(app.orders.lines(h.orderId()));
        // like a PO form: the total is the sum of the lines (the shop header also carries shipping and promotions)
        total.setText(lines.rows.stream().map(l -> l.price().multiply(java.math.BigDecimal.valueOf(l.qty())))
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
        lines.editable = editable;
        warehouseLov.setEnabled(editable);
        dffBtn.setEnabled(editable);
        approveBtn.setEnabled(editable);
        refreshRefs();
        if (lines.getRowCount() > 0) table.setRowSelectionInterval(0, 0);
        app.record(1, 1);
    }

    private void refreshRefs() {
        refsModel.setRowCount(0);
        if (current == null) return;
        for (OrderLine l : lines.rows) {
            for (CertRec r : app.orders.certs(current.orderId(), l.seq()))
                refsModel.addRow(new Object[]{"Záznam o certifikácii (riadok " + l.seq() + ")", r.recId(), r.scheme() + ", " + r.certNo()});
        }
        for (Planned p : app.logistics.plannedByOrder(current.orderId()))
            refsModel.addRow(new Object[]{"Plánovaná dodávka (riadok " + p.itemSeq() + ")", p.planId(),
                    p.state() + (p.slotDate() == null ? "" : " " + p.slotDate() + " " + p.slotTime())});
    }

    private void showItem() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= lines.rows.size()) {
            item.setText("");
            itemDesc.setText("");
            return;
        }
        item.setText(lines.rows.get(r).productId());
        itemDesc.setText(lines.rows.get(r).description());
        app.record(r + 1, lines.rows.size());
    }

    private void pickWarehouse() {
        if (current == null) return;
        String[] r = new LovDialog(app.frame, "Sklady", new String[]{"Kód", "Názov"}, app.orders.warehouses(), "").choose();
        if (r != null) {
            facilityId = r[0];
            warehouse.setText(r[1]);
            dirty = true;
            app.message("Sklad dodania: " + r[1]);
        }
        app.frame.toFront();
    }

    private void editLineDff() {
        int r = table.getSelectedRow();
        if (r < 0) {
            app.message("FRM-40100: Vyberte riadok.");
            return;
        }
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        LineExt result = new LineDffDialog(app.frame, lines.ext.get(lines.rows.get(r).seq())).ask();
        if (result != null) {
            lines.ext.put(lines.rows.get(r).seq(), result);
            lines.fireTableRowsUpdated(r, r);
            dirty = true;
            app.message("Údaje riadku " + lines.rows.get(r).seq() + " zmenené, uložte ich (Ctrl+S).");
        }
    }

    private void showTerms() {
        JOptionPane.showMessageDialog(app.frame, "Platobné podmienky: 14 dní\nDodacie podmienky: DAP\n(len na čítanie, ukážka)", "Podmienky a ustanovenia", JOptionPane.PLAIN_MESSAGE);
    }

    @Override
    public void save() {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        if (current == null || !dirty) {
            app.message("FRM-40401: Žiadne zmeny na uloženie.");
            return;
        }
        if (!"ORDER_CREATED".equals(current.statusId())) {
            app.message("FRM-40654: Objednávku v stave " + current.status() + " nemožno meniť.");
            return;
        }
        Map<String, LocalDate> required = new LinkedHashMap<>();
        for (OrderLine l : lines.rows) {
            String t = lines.requiredText.getOrDefault(l.seq(), "").trim();
            try {
                if (!t.isEmpty()) required.put(l.seq(), LocalDate.parse(t));
                else required.put(l.seq(), null);
            } catch (DateTimeParseException e) {
                app.message("FRM-50026: Dátum musí mať tvar RRRR-MM-DD.");
                return;
            }
        }
        try {
            app.orders.saveOrder(current.orderId(), facilityId, lines.ext, required);
            dirty = false;
            app.message("FRM-40400: Transakcia dokončená: použitých a uložených záznamov: " + lines.rows.size() + ".");
        } catch (RuntimeException e) {
            app.message("FRM-40508: Chyba ORACLE: nedá sa vložiť záznam. " + e.getMessage());
        }
    }

    private void approve() {
        if (current == null) return;
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        if (dirty) {
            app.message("FRM-40403: Najprv uložte zmeny (Ctrl+S).");
            return;
        }
        try {
            app.orders.approve(current.orderId(), app.user);
            String no = current.orderId();
            load(app.orders.findOrder(no).orElseThrow());
            app.message("Objednávka " + no + " bola schválená.");
        } catch (OrderDao.BusinessException e) {
            app.message(e.getMessage());
        } catch (RuntimeException e) {
            app.message("FRM-40508: Chyba ORACLE: " + e.getMessage());
        }
    }

    // ---- lines block ----------------------------------------------------------------------------------------------

    private class LinesModel extends AbstractTableModel {
        private final String[] cols = {"Č.", "Typ", "Položka", "Popis", "MJ", "Množstvo", "Cena", "Požadované k", "Logistika"};
        List<OrderLine> rows = List.of();
        final Map<String, LineExt> ext = new LinkedHashMap<>();
        final Map<String, String> requiredText = new HashMap<>();
        boolean editable;

        void set(List<OrderLine> in) {
            rows = in;
            ext.clear();
            requiredText.clear();
            for (OrderLine l : in) {
                ext.put(l.seq(), l.ext());
                requiredText.put(l.seq(), l.requiredDate() == null ? "" : l.requiredDate().toString());
            }
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public boolean isCellEditable(int r, int c) { return editable && c == 7; }

        @Override
        public Object getValueAt(int r, int c) {
            OrderLine l = rows.get(r);
            return switch (c) {
                case 0 -> l.seq();
                case 1 -> "Tovar";
                case 2 -> l.productId();
                case 3 -> l.description();
                case 4 -> l.uom();
                case 5 -> l.qty();
                case 6 -> l.price();
                case 7 -> requiredText.getOrDefault(l.seq(), "");
                default -> ext.get(l.seq()).release();
            };
        }

        @Override
        public void setValueAt(Object v, int r, int c) {
            if (c != 7) return;
            requiredText.put(rows.get(r).seq(), String.valueOf(v));
            dirty = true;
            fireTableCellUpdated(r, c);
        }
    }
}
