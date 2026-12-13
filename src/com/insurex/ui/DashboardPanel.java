package com.insurex.ui;

import com.insurex.dao.PolicyDao;
import com.insurex.db.Database;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Home screen: summary cards (SQL aggregates) and a policies-by-type bar chart. */
public class DashboardPanel extends JPanel implements Refreshable {

    private final JLabel customers = new JLabel("0");
    private final JLabel activePolicies = new JLabel("0");
    private final JLabel coverage = new JLabel("0");
    private final JLabel premium = new JLabel("0");
    private final JLabel pendingClaims = new JLabel("0");
    private final JLabel approvedAmount = new JLabel("0");
    private final BarChart chart = new BarChart();
    private final PolicyDao policyDao = new PolicyDao();

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        setBackground(Ui.BG);

        JLabel title = new JLabel("Dashboard");
        title.setFont(Ui.TITLE);
        title.setForeground(Ui.PRIMARY);
        add(title, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(2, 3, 16, 16));
        cards.setOpaque(false);
        cards.add(card("Total Customers", customers, Ui.ACCENT));
        cards.add(card("Active Policies", activePolicies, Ui.SUCCESS));
        cards.add(card("Total Coverage (INR)", coverage, Ui.PRIMARY));
        cards.add(card("Yearly Premium (INR)", premium, new Color(0x8E44AD)));
        cards.add(card("Pending Claims", pendingClaims, Ui.WARN));
        cards.add(card("Approved Claims (INR)", approvedAmount, Ui.DANGER));

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(cards, BorderLayout.NORTH);
        center.add(chart, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        refresh();
    }

    private JPanel card(String caption, JLabel value, Color color) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(Ui.CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, color),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        JLabel cap = new JLabel(caption);
        cap.setFont(Ui.BOLD);
        cap.setForeground(Ui.GREY);
        value.setFont(Ui.TITLE.deriveFont(28f));
        value.setForeground(color);
        p.add(cap, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(200, 90));
        return p;
    }

    @Override
    public void refresh() {
        try {
            customers.setText(fmt(Database.scalar("SELECT COUNT(*) FROM customers")));
            activePolicies.setText(fmt(Database.scalar("SELECT COUNT(*) FROM policies WHERE status='Active'")));
            coverage.setText(fmt(Database.scalar("SELECT COALESCE(SUM(coverage),0) FROM policies WHERE status='Active'")));
            premium.setText(fmt(Database.scalar("SELECT COALESCE(SUM(premium),0) FROM policies WHERE status='Active'")));
            pendingClaims.setText(fmt(Database.scalar("SELECT COUNT(*) FROM claims WHERE status='Pending'")));
            approvedAmount.setText(fmt(Database.scalar("SELECT COALESCE(SUM(amount),0) FROM claims WHERE status='Approved'")));
            chart.setData(policyDao.countByType());
        } catch (SQLException ex) {
            Ui.error(this, "Database error: " + ex.getMessage());
        }
    }

    private static String fmt(double v) {
        return String.format("%,.0f", v);
    }

    /** Tiny hand-drawn bar chart (no external library needed). */
    private static final class BarChart extends JPanel {
        private Map<String, Integer> data = new LinkedHashMap<>();

        BarChart() {
            setBackground(Ui.CARD);
            setBorder(BorderFactory.createLineBorder(new Color(0xD5DCE6)));
        }

        void setData(Map<String, Integer> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setFont(Ui.BOLD.deriveFont(15f));
            g2.setColor(Ui.PRIMARY);
            g2.drawString("Policies by type", 20, 28);

            if (data.isEmpty()) {
                g2.setFont(Ui.FONT);
                g2.setColor(Ui.GREY);
                g2.drawString("No policies yet.", 20, 60);
                g2.dispose();
                return;
            }

            int max = data.values().stream().mapToInt(Integer::intValue).max().orElse(1);
            int left = 30, bottom = getHeight() - 36, top = 50;
            int slot = Math.max(60, (getWidth() - left - 20) / data.size());
            int barW = Math.min(70, slot - 24);
            Color[] palette = {Ui.ACCENT, Ui.SUCCESS, Ui.WARN, new Color(0x8E44AD), Ui.DANGER};

            int i = 0;
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                int h = (int) ((bottom - top) * (e.getValue() / (double) max));
                int x = left + i * slot + (slot - barW) / 2;
                g2.setColor(palette[i % palette.length]);
                g2.fillRoundRect(x, bottom - h, barW, h, 8, 8);

                g2.setFont(Ui.BOLD);
                g2.setColor(Color.DARK_GRAY);
                FontMetrics fm = g2.getFontMetrics();
                String count = String.valueOf(e.getValue());
                g2.drawString(count, x + (barW - fm.stringWidth(count)) / 2, bottom - h - 6);
                g2.drawString(e.getKey(), x + (barW - fm.stringWidth(e.getKey())) / 2, bottom + 20);
                i++;
            }
            g2.setColor(new Color(0xB0B8C4));
            g2.drawLine(left, bottom, getWidth() - 20, bottom);
            g2.dispose();
        }
    }
}
