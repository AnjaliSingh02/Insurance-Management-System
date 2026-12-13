package com.insurex.ui;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;

/** The main window: a header bar and one tab per screen. */
public class MainFrame extends JFrame {

    public MainFrame() {
        super("InsureX - Insurance Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1240, 740);
        setMinimumSize(new Dimension(1050, 620));
        setLocationRelativeTo(null);
        getContentPane().setBackground(Ui.BG);
        setLayout(new BorderLayout());

        // header
        JLabel name = new JLabel("InsureX");
        name.setFont(Ui.TITLE.deriveFont(24f));
        name.setForeground(java.awt.Color.WHITE);
        JLabel sub = new JLabel("   Insurance Management System");
        sub.setFont(Ui.FONT.deriveFont(14f));
        sub.setForeground(new java.awt.Color(0xCFE3FA));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Ui.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        JPanel titles = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        titles.setOpaque(false);
        titles.add(name);
        titles.add(sub);
        header.add(titles, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        // tabs
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Ui.BOLD.deriveFont(14f));
        tabs.addTab("Dashboard", new DashboardPanel());
        tabs.addTab("Customers", new CustomerPanel());
        tabs.addTab("Policies", new PolicyPanel());
        tabs.addTab("Claims", new ClaimPanel());
        tabs.addTab("Project Info", new InfoPanel());

        // reload the data every time a tab is opened so all screens stay in sync
        tabs.addChangeListener(e -> {
            Component selected = tabs.getSelectedComponent();
            if (selected instanceof Refreshable r) {
                r.refresh();
            }
        });
        add(tabs, BorderLayout.CENTER);
    }
}
