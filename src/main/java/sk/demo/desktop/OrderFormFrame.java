package sk.demo.desktop;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/**
 * Oracle Forms look-alike: one block (ORDER) with items, a toolbar, keyboard shortcuts
 * (F8 = Execute Query, F9 = List of Values, Ctrl+S = Save) and a status line with FRM- messages.
 * Every component has a name "BLOCK.ITEM" (like Forms item names); tests find components by these names.
 */
public class OrderFormFrame extends JFrame {
    private final OrderRepository repo;
    private final String user;

    final JTextField orderId = field("ORDER.ORDER_ID", 14, true);
    final JTextField customer = field("ORDER.CUSTOMER", 28, false);
    final JTextField status = field("ORDER.STATUS", 18, false);
    final JTextField deliveryDate = field("ORDER.DELIVERY_DATE", 10, true);
    final JTextField warehouse = field("ORDER.WAREHOUSE", 18, false);
    final JTextArea note = new JTextArea(4, 32);
    final JLabel message = new JLabel(" ");
    final JLabel recordInfo = new JLabel("Record: 0/0");

    private String warehouseId;
    private String loadedOrderId;

    public OrderFormFrame(OrderRepository repo, String user) {
        super("Dispečing objednávok (Forms stand-in)");
        this.repo = repo;
        this.user = user;
        setName("ORDERS_DESKTOP");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        UIManager.put("TextField.inactiveBackground", new Color(0xE8E8E8));

        note.setName("ORDER.NOTE");
        note.setLineWrap(true);
        message.setName("STATUS_BAR.MESSAGE");
        recordInfo.setName("STATUS_BAR.RECORD");

        JButton query = button("TOOLBAR.EXECUTE_QUERY", "Execute Query (F8)", e -> executeQuery());
        JButton save = button("TOOLBAR.SAVE", "Save (Ctrl+S)", e -> save());
        JButton clear = button("TOOLBAR.CLEAR", "Clear", e -> clear());
        JButton lov = button("ORDER.WAREHOUSE_LOV", "...", e -> openWarehouseLov());
        lov.setToolTipText("List of Values (F9)");
        lov.setMargin(new Insets(0, 4, 0, 4));

        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        toolbar.add(query);
        toolbar.add(save);
        toolbar.add(clear);

        JPanel block = new JPanel(new GridBagLayout());
        block.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), "ORDER",
                TitledBorder.LEFT, TitledBorder.TOP));
        int row = 0;
        addRow(block, row++, "Order No.", orderId, null);
        addRow(block, row++, "Customer", customer, null);
        addRow(block, row++, "Status", status, null);
        addRow(block, row++, "Delivery date (YYYY-MM-DD)", deliveryDate, null);
        addRow(block, row++, "Warehouse", warehouse, lov);
        addRow(block, row, "Dispatch note", new JScrollPane(note), null);

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createLoweredBevelBorder());
        statusBar.add(message, BorderLayout.CENTER);
        statusBar.add(recordInfo, BorderLayout.EAST);

        getContentPane().add(toolbar, BorderLayout.NORTH);
        getContentPane().add(block, BorderLayout.CENTER);
        getContentPane().add(statusBar, BorderLayout.SOUTH);

        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_F8, 0), "query", this::executeQuery);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0), "lov", this::openWarehouseLov);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_S, KeyEvent.CTRL_DOWN_MASK), "save", this::save);
        orderId.addActionListener(e -> executeQuery());

        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
        setMessage("Enter an order number and press F8.");
    }

    // ---- actions ---------------------------------------------------------------------------

    void executeQuery() {
        if (orderId.getText().isBlank()) {
            setMessage("FRM-40202: Field must be entered.");
            return;
        }
        try {
            Optional<OrderRecord> found = repo.findOrder(orderId.getText().trim());
            if (found.isEmpty()) {
                clearDetail();
                recordInfo.setText("Record: 0/0");
                setMessage("FRM-40350: Query caused no records to be retrieved.");
                return;
            }
            OrderRecord o = found.get();
            loadedOrderId = o.orderId();
            customer.setText(o.customer());
            status.setText(o.statusDescription() != null ? o.statusDescription() : o.statusId());
            deliveryDate.setText(o.estimatedDeliveryDate() == null ? "" : o.estimatedDeliveryDate().toString());
            warehouseId = o.facilityId();
            warehouse.setText(o.facilityId() == null ? "" : o.facilityId());
            note.setText("");
            recordInfo.setText("Record: 1/1");
            setMessage("Order " + o.orderId() + " retrieved.");
        } catch (RuntimeException ex) {
            setMessage("FRM-40505: ORACLE error: unable to perform query. " + ex.getMessage());
        }
    }

    void openWarehouseLov() {
        try {
            String[] chosen = new LovDialog(this, "Warehouses", repo.warehouses()).choose();
            if (chosen != null) {
                warehouseId = chosen[0];
                warehouse.setText(chosen[0]);
                setMessage("Warehouse: " + chosen[1]);
            }
            // like Forms: after the LOV the cursor goes to the next item. Also re-activates the window
            // when no window manager does it (Xvfb in CI).
            toFront();
            (chosen != null ? deliveryDate : warehouse).requestFocus();
        } catch (RuntimeException ex) {
            setMessage("FRM-41830: List of Values contains no entries. " + ex.getMessage());
        }
    }

    void save() {
        if (loadedOrderId == null) {
            setMessage("FRM-40401: No changes to save.");
            return;
        }
        LocalDate date = null;
        if (!deliveryDate.getText().isBlank()) {
            try {
                date = LocalDate.parse(deliveryDate.getText().trim());
            } catch (DateTimeParseException e) {
                setMessage("FRM-50026: Date must be entered in a format like YYYY-MM-DD.");
                deliveryDate.requestFocusInWindow();
                return;
            }
        }
        try {
            repo.saveDispatch(loadedOrderId, date, warehouseId, note.getText(), user);
            setMessage("FRM-40400: Transaction complete: 1 records applied and saved.");
        } catch (RuntimeException ex) {
            setMessage("FRM-40508: ORACLE error: unable to INSERT record. " + ex.getMessage());
        }
    }

    void clear() {
        orderId.setText("");
        clearDetail();
        recordInfo.setText("Record: 0/0");
        setMessage("Enter an order number and press F8.");
        orderId.requestFocusInWindow();
    }

    // ---- helpers ---------------------------------------------------------------------------

    private void clearDetail() {
        loadedOrderId = null;
        warehouseId = null;
        customer.setText("");
        status.setText("");
        deliveryDate.setText("");
        warehouse.setText("");
        note.setText("");
    }

    private void setMessage(String text) {
        message.setText(text);
    }

    private static JTextField field(String name, int cols, boolean editable) {
        JTextField f = new JTextField(cols);
        f.setName(name);
        f.setEditable(editable);
        f.getAccessibleContext().setAccessibleName(name); // what Java Access Bridge would expose
        return f;
    }

    private static JButton button(String name, String text, java.awt.event.ActionListener l) {
        JButton b = new JButton(text);
        b.setName(name);
        b.addActionListener(l);
        return b;
    }

    private static void addRow(JPanel p, int row, String label, JComponent comp, JComponent extra) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 8, 4, 8);
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.EAST;
        JLabel l = new JLabel(label);
        l.setLabelFor(comp);
        p.add(l, c);
        c.gridx = 1;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(comp, c);
        if (extra != null) {
            c.gridx = 2;
            c.fill = GridBagConstraints.NONE;
            p.add(extra, c);
        }
    }

    private void bindKey(KeyStroke ks, String name, Runnable action) {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(ks, name);
        getRootPane().getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }
}
