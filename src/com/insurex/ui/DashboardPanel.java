package com.insurex.ui;

import com.insurex.dao.PolicyDao;
import com.insurex.db.Database;
import com.insurex.service.ActivityLogger;
import com.insurex.service.BackupService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.io.File;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/**
 * Home screen: summary cards (SQL aggregates), policies-by-type bar chart,
 * 2D Object[][] summary matrix report, and binary DB backup via SwingWorker.
 */
public class DashboardPanel extends JPanel implements Refreshable {

    private record DashboardSnapshot(
            double totalCustomers,
            double activePolicies,
            double totalCoverage,
            double yearlyPremium,
            double pendingClaims,
            double approvedClaims,
            Map<String, Integer> chartData,
            Object[][] matrixData) {
    }

    private final JLabel customers = new JLabel("0");
    private final JLabel activePolicies = new JLabel("0");
    private final JLabel coverage = new JLabel("0");
    private final JLabel premium = new JLabel("0");
    private final JLabel pendingClaims = new JLabel("0");
    private final JLabel approvedAmount = new JLabel("0");
    private final BarChart chart = new BarChart();
    private final PolicyDao policyDao = new PolicyDao();

    private Object[][] latestMatrix = new Object[0][];
    private volatile SwingWorker<?, ?> lastWorker;

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        setBackground(Ui.BG);

        JLabel title = new JLabel("Dashboard");
        title.setFont(Ui.TITLE);
        title.setForeground(Ui.PRIMARY);

        JButton refreshBtn = Ui.button("Refresh", Ui.ACCENT);
        JButton matrixBtn = Ui.button("Summary Matrix", new Color(0x8E44AD));
        JButton backupBtn = Ui.button("Backup DB", new Color(0x16A085));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(refreshBtn);
        actions.add(matrixBtn);
        actions.add(backupBtn);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(title, BorderLayout.WEST);
        top.add(actions, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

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

        refreshBtn.addActionListener(e -> refresh());
        matrixBtn.addActionListener(e -> showSummaryMatrixDialog());
        backupBtn.addActionListener(e -> runBackup());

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

    /** Loads dashboard metrics off the EDT using SwingWorker. */
    @Override
    public void refresh() {
        SwingWorker<DashboardSnapshot, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardSnapshot doInBackground() throws SQLException {
                return new DashboardSnapshot(
                        Database.scalar("SELECT COUNT(*) FROM customers"),
                        Database.scalar("SELECT COUNT(*) FROM policies WHERE status='Active'"),
                        Database.scalar("SELECT COALESCE(SUM(coverage),0) FROM policies WHERE status='Active'"),
                        Database.scalar("SELECT COALESCE(SUM(premium),0) FROM policies WHERE status='Active'"),
                        Database.scalar("SELECT COUNT(*) FROM claims WHERE status='Pending'"),
                        Database.scalar("SELECT COALESCE(SUM(amount),0) FROM claims WHERE status='Approved'"),
                        policyDao.countByType(),
                        policyDao.summaryMatrix()
                );
            }

            @Override
            protected void done() {
                try {
                    DashboardSnapshot s = get();
                    customers.setText(fmt(s.totalCustomers()));
                    activePolicies.setText(fmt(s.activePolicies()));
                    coverage.setText(fmt(s.totalCoverage()));
                    premium.setText(fmt(s.yearlyPremium()));
                    pendingClaims.setText(fmt(s.pendingClaims()));
                    approvedAmount.setText(fmt(s.approvedClaims()));
                    latestMatrix = s.matrixData();
                    chart.setData(s.chartData());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    Ui.error(DashboardPanel.this, "Database error: " + cause.getMessage());
                }
            }
        };
        lastWorker = worker;
        worker.execute();
    }

    /** Displays the 2D Object[][] policy summary matrix inside a styled table dialog. */
    private void showSummaryMatrixDialog() {
        String[] cols = {"Policy Type", "Total Policies", "Active Policies", "Active Coverage (INR)", "Active Premium (INR)"};
        DefaultTableModel tm = new DefaultTableModel(latestMatrix, cols) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable matrixTable = new JTable(tm);
        Ui.styleTable(matrixTable);
        JScrollPane scroll = new JScrollPane(matrixTable);
        scroll.setPreferredSize(new Dimension(640, 220));
        JOptionPane.showMessageDialog(this, scroll, "Policy Summary Matrix (2D Array Report)",
                JOptionPane.PLAIN_MESSAGE);
    }

    /** Copies data/insurex.mv.db using FileInputStream/FileOutputStream inside a SwingWorker. */
    private void runBackup() {
        SwingWorker<Long, Void> worker = new SwingWorker<>() {
            @Override
            protected Long doInBackground() throws Exception {
                File db = new File("data/insurex.mv.db");
                File backup = new File("data/insurex-backup.mv.db");
                File meta = new File("data/backup.properties");
                long bytes = BackupService.backupDatabase(db, backup, meta);
                ActivityLogger.getInstance().log("DB_BACKUP", bytes + " bytes -> " + backup.getPath());
                return bytes;
            }

            @Override
            protected void done() {
                try {
                    long bytes = get();
                    JOptionPane.showMessageDialog(DashboardPanel.this,
                            String.format("Database backed up successfully (%,d bytes)%nto data/insurex-backup.mv.db", bytes),
                            "Backup Complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    Ui.error(DashboardPanel.this, "Backup failed: " + cause.getMessage());
                }
            }
        };
        lastWorker = worker;
        worker.execute();
    }

    /** Blocks until the latest SwingWorker finishes (used by tests). */
    public void awaitWorker() throws Exception {
        SwingWorker<?, ?> w = lastWorker;
        if (w != null && !w.isDone()) {
            w.get();
        }
    }

    /** Exposes latest 2D summary matrix for reporting/tests. */
    public Object[][] getLatestMatrix() {
        return latestMatrix;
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
