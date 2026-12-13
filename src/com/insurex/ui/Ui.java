package com.insurex.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Enumeration;

/** Colours, fonts and small factory methods so every screen looks the same. */
public final class Ui {

    public static final Color PRIMARY = new Color(0x1F4E79);
    public static final Color ACCENT = new Color(0x2E86DE);
    public static final Color BG = new Color(0xF4F6FA);
    public static final Color CARD = Color.WHITE;
    public static final Color GREY = new Color(0x7F8C8D);
    public static final Color DANGER = new Color(0xC0392B);
    public static final Color SUCCESS = new Color(0x27AE60);
    public static final Color WARN = new Color(0xE67E22);

    public static final Font FONT = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD = FONT.deriveFont(Font.BOLD);
    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 20);

    private Ui() {
    }

    /** Sets one default font for every Swing component. */
    public static void applyGlobalFont() {
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof FontUIResource) {
                UIManager.put(key, new FontUIResource(FONT));
            }
        }
    }

    public static JButton button(String text, Color background) {
        return new RoundButton(text, background);
    }

    public static JTextField textField() {
        JTextField f = new JTextField();
        f.setFont(FONT);
        f.setPreferredSize(new Dimension(180, 30));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC8D0DC)),
                BorderFactory.createEmptyBorder(2, 6, 2, 6)));
        return f;
    }

    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> c = new JComboBox<>(items);
        c.setFont(FONT);
        c.setBackground(Color.WHITE);
        c.setPreferredSize(new Dimension(180, 30));
        return c;
    }

    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(BOLD);
        l.setForeground(new Color(0x34495E));
        return l;
    }

    /** Gives a JTable the striped, modern look used in the whole app. */
    public static void styleTable(JTable table) {
        table.setRowHeight(28);
        table.setFont(FONT);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(0xE3E8EF));
        table.setSelectionBackground(new Color(0xCFE3FA));
        table.setSelectionForeground(Color.BLACK);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(100, 32));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                           boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                setBackground(PRIMARY);
                setForeground(Color.WHITE);
                setFont(BOLD);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        });

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                           boolean focus, int row, int col) {
                Object shown = (v instanceof Double d) ? String.format("%,.2f", d) : v;
                super.getTableCellRendererComponent(t, shown, sel, false, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                setHorizontalAlignment(v instanceof Number ? RIGHT : LEFT);
                if (!sel) {
                    setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF7F9FC));
                }
                // colour the Status column
                setForeground(Color.BLACK);
                if (!sel && "Status".equals(t.getColumnName(col)) && v != null) {
                    switch (v.toString()) {
                        case "Active", "Approved" -> setForeground(SUCCESS);
                        case "Pending" -> setForeground(WARN);
                        case "Expired", "Cancelled", "Rejected" -> setForeground(DANGER);
                        default -> { }
                    }
                    setFont(BOLD);
                } else {
                    setFont(FONT);
                }
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
        table.setDefaultRenderer(Number.class, cellRenderer);
        table.setDefaultRenderer(Double.class, cellRenderer);
        table.setDefaultRenderer(Float.class, cellRenderer);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Please check", JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** A flat rounded button that looks the same on every Look-and-Feel. */
    private static final class RoundButton extends JButton {
        private final Color base;

        RoundButton(String text, Color base) {
            super(text);
            this.base = base;
            setFont(BOLD);
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            int width = Math.max(100, getFontMetrics(BOLD).stringWidth(text) + 28);
            setPreferredSize(new Dimension(width, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = base;
            if (getModel().isPressed()) {
                c = base.darker();
            } else if (getModel().isRollover()) {
                c = base.brighter();
            }
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
