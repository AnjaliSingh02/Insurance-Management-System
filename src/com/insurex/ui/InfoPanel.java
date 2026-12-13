package com.insurex.ui;

import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;

/** "Project Info" tab: objectives, functionality and future scope (handy for the viva). */
public class InfoPanel extends JPanel {

    private static final String HTML = """
            <html><body style='font-family:sans-serif; font-size:13px; margin:14px;'>

            <h1 style='color:#1F4E79;'>InsureX - Insurance Management System</h1>
            <p>A desktop application built with <b>Java Swing</b> (user interface) and
            <b>JDBC</b> (database connectivity) using the embedded <b>H2</b> database.</p>

            <h2 style='color:#1F4E79;'>Objectives</h2>
            <ul>
              <li>Replace paper registers with a simple, computerised record system for an insurance agency.</li>
              <li>Store customers, policies and claims in a relational database using JDBC.</li>
              <li>Provide complete CRUD (Create, Read, Update, Delete) operations on every entity.</li>
              <li>Validate user input so that wrong data never reaches the database.</li>
              <li>Give quick insight into the business through a summary dashboard.</li>
            </ul>

            <h2 style='color:#1F4E79;'>Functionality</h2>
            <ul>
              <li><b>Dashboard</b> - total customers, active policies, total coverage, yearly premium,
                  pending claims, approved claim amount and a chart of policies by type.</li>
              <li><b>Customers</b> - add, view, update, delete and search customers.</li>
              <li><b>Policies</b> - issue policies (Life, Health, Vehicle, Home, Travel) to a customer,
                  update status (Active / Expired / Cancelled), delete and search.</li>
              <li><b>Claims</b> - file claims against policies and track them (Pending / Approved / Rejected).</li>
              <li><b>Business rules</b> - claim amount cannot exceed policy coverage; claims can only be filed
                  on Active policies; end date must be after start date; phone must be 10 digits;
                  deleting a customer also deletes their policies and claims (ON DELETE CASCADE).</li>
              <li><b>Table features</b> - click a column header to sort, click a row to edit it, search by keyword.</li>
              <li><b>CSV Import/Export &amp; Backup</b> - export/import CSV files via character streams &amp;
                  <code>StreamTokenizer</code>, and back up the H2 database via binary byte streams.</li>
              <li><b>Concurrency</b> - database &amp; file operations run off the EDT via <code>SwingWorker</code>,
                  while a producer-consumer <code>ActivityLogger</code> thread writes audit logs asynchronously.</li>
            </ul>

            <h2 style='color:#1F4E79;'>Design (architecture)</h2>
            <ul>
              <li><b>model</b> - Customer, Policy, Claim (plain Java records).</li>
              <li><b>dao</b> - CustomerDao, PolicyDao, ClaimDao: every SQL statement (PreparedStatement) lives here.</li>
              <li><b>db</b> - Database: JDBC connection, table creation and sample data.</li>
              <li><b>service</b> - CsvService, BackupService, ActivityLogger (file I/O streams and multithreading).</li>
              <li><b>ui</b> - Swing screens. Generic CrudPanel&lt;D&gt; is a reusable base class for the three CRUD screens.</li>
              <li><b>Tables</b> - customers (1) &rarr; (many) policies (1) &rarr; (many) claims, linked by foreign keys.</li>
            </ul>

            <h2 style='color:#1F4E79;'>Future scope</h2>
            <ul>
              <li>Login with roles (Admin, Agent, Customer) and encrypted passwords.</li>
              <li>Premium calculator based on age, policy type and coverage.</li>
              <li>Automatic renewal reminders by email / SMS before the end date.</li>
              <li>Premium payment tracking with receipts exported as PDF.</li>
              <li>Move to MySQL / PostgreSQL for multi-user access over a network.</li>
              <li>Reports and charts exported to Excel; document upload for claims.</li>
              <li>A Spring Boot REST backend with web / mobile front end on the same database.</li>
            </ul>

            </body></html>
            """;

    public InfoPanel() {
        setLayout(new BorderLayout());
        setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JEditorPane pane = new JEditorPane("text/html", HTML);
        pane.setEditable(false);
        pane.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(pane);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(0xD5DCE6)));
        add(scroll, BorderLayout.CENTER);
    }
}
