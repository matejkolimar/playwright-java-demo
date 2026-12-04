package sk.demo.forms;

import javax.swing.*;
import javax.swing.border.BevelBorder;
import javax.swing.border.Border;
import javax.swing.border.LineBorder;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;

/**
 * The look of an Oracle Forms 10g/11g screen in Java (Metal "steel" theme, blue-grey canvas, white/grey/yellow fields).
 * Colours and layout are inspired by the real screens, nothing is copied from them.
 */
final class FormsLook {
    static final Color CANVAS = new Color(0x6F, 0x8C, 0xB5);
    static final Color CANVAS_DARK = new Color(0x4F, 0x6B, 0x93);
    static final Color FIELD_RO = new Color(0xC8, 0xC8, 0xC8);
    static final Color FIELD_REQ = new Color(0xFF, 0xF1, 0xA6);
    static final Color GRID_BG = new Color(0xC9, 0xCB, 0xD2);
    static final Color BTN = new Color(0xD7, 0xDB, 0xE3);
    static final Font FONT = new Font("SansSerif", Font.PLAIN, 12);

    private FormsLook() {}

    static void install() {
        try {
            MetalLookAndFeel.setCurrentTheme(new DefaultMetalTheme());
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        UIManager.put("Label.font", FONT);
        UIManager.put("TextField.font", FONT);
        UIManager.put("Button.font", FONT);
        UIManager.put("Table.font", FONT);
        UIManager.put("TableHeader.font", FONT);
        UIManager.put("List.font", FONT);
        UIManager.put("ComboBox.font", FONT);
        UIManager.put("TabbedPane.font", FONT);
        UIManager.put("Menu.font", FONT);
        UIManager.put("MenuItem.font", FONT);
        UIManager.put("TextArea.font", FONT);
        UIManager.put("OptionPane.messageFont", FONT);
    }

    static JPanel canvas(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setBackground(CANVAS);
        return p;
    }

    static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Color.BLACK);
        l.setHorizontalAlignment(SwingConstants.RIGHT);
        return l;
    }

    enum Mode { EDIT, READONLY, REQUIRED }

    static JTextField field(String name, int cols, Mode mode) {
        JTextField f = new JTextField(cols);
        f.setName(name);
        f.getAccessibleContext().setAccessibleName(name);
        f.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(0x55, 0x55, 0x55)), BorderFactory.createEmptyBorder(1, 3, 1, 3)));
        setMode(f, mode);
        return f;
    }

    static void setMode(JTextField f, Mode mode) {
        f.setEditable(mode != Mode.READONLY);
        f.setFocusable(mode != Mode.READONLY);
        f.setBackground(switch (mode) {
            case EDIT -> Color.WHITE;
            case READONLY -> FIELD_RO;
            case REQUIRED -> FIELD_REQ;
        });
    }

    static JButton button(String name, String text) {
        JButton b = new JButton(text);
        b.setName(name);
        b.getAccessibleContext().setAccessibleName(name);
        b.setBackground(BTN);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(0x40, 0x40, 0x40)), BorderFactory.createEmptyBorder(3, 12, 3, 12)));
        return b;
    }

    static void styleTable(JTable t) {
        t.setBackground(GRID_BG);
        t.setGridColor(new Color(0x80, 0x88, 0x99));
        t.setRowHeight(22);
        t.setSelectionBackground(new Color(0x2A, 0x4E, 0xD0));
        t.setSelectionForeground(Color.WHITE);
        t.setShowGrid(true);
        t.setFillsViewportHeight(true);
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        DefaultTableCellRenderer hr = new DefaultTableCellRenderer();
        hr.setHorizontalAlignment(SwingConstants.LEFT);
        hr.setBackground(CANVAS);
        hr.setForeground(Color.BLACK);
        hr.setFont(FONT.deriveFont(Font.BOLD));
        h.setDefaultRenderer(hr);
    }

    static Border bevel() { return BorderFactory.createBevelBorder(BevelBorder.LOWERED); }

    static GridBagConstraints gbc(int x, int y) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.insets = new Insets(2, 4, 2, 4);
        c.anchor = GridBagConstraints.EAST;
        return c;
    }
}
