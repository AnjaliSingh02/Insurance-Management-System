package com.insurex.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;

/**
 * Base class for the Customers, Policies and Claims screens.
 *
 * It builds the common layout (search bar, table on the left, form + buttons on
 * the right) and wires the CRUD buttons. Each subclass only supplies the form
 * fields and the code that talks to its DAO.
 */
public abstract class CrudPanel extends JPanel implements Refreshable {

    /** Something that touches the database and may fail. */
    private interface DbAction {
        void run() throws SQLException;
    }

    protected final DefaultTableModel model;
    protected final JTable table;
    protected final JTextField searchField = Ui.textField();
    /** Index (in the model / in the subclass' row list) of the selected row, or -1. */
    protected int selectedIndex = -1;

    private final JPanel form = new JPanel(new GridBagLayout());
    private final JLabel message = new JLabel(" ");
    private int formRow = 0;

    protected CrudPanel(String title, String[] columns) {
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        setBackground(Ui.BG);

        // ---- top bar: title + search ----
        JLabel heading = new JLabel(title);
        heading.setFont(Ui.TITLE);
        heading.setForeground(Ui.PRIMARY);

        JButton searchBtn = Ui.button("Search", Ui.ACCENT);
        JButton showAllBtn = Ui.button("Show All", Ui.GREY);
        searchField.setPreferredSize(new Dimension(230, 32));
        searchField.setToolTipText("Type a keyword and press Enter");

        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchBox.setOpaque(false);
        searchBox.add(searchField);
        searchBox.add(searchBtn);
        searchBox.add(showAllBtn);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading, BorderLayout.WEST);
        top.add(searchBox, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // ---- table ----
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int c) {
                return getRowCount() > 0 && getValueAt(0, c) != null ? getValueAt(0, c).getClass() : Object.class;
            }
        };
        table = new JTable(model);
        Ui.styleTable(table);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(60);   // narrow ID column
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                selectedIndex = table.convertRowIndexToModel(table.getSelectedRow());
                fillForm(selectedIndex);
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(0xD5DCE6)));
        add(scroll, BorderLayout.CENTER);

        // ---- search actions ----
        searchBtn.addActionListener(e -> run(() -> loadRows(searchField.getText())));
        searchField.addActionListener(e -> run(() -> loadRows(searchField.getText())));
        showAllBtn.addActionListener(e -> {
            searchField.setText("");
            run(() -> loadRows(""));
        });
    }

    // ------------------------------------------------------------------
    // Methods the subclasses implement
    // ------------------------------------------------------------------

    /** Loads rows matching the keyword into the table (and the subclass' own list). */
    protected abstract void loadRows(String keyword) throws SQLException;

    protected abstract void onAdd() throws SQLException;

    protected abstract void onUpdate() throws SQLException;

    protected abstract void onDelete() throws SQLException;

    /** Copies the selected table row into the form fields. */
    protected abstract void fillForm(int modelRow);

    /** Empties the form fields. */
    protected abstract void clearFields();

    /** Optional: reload drop-down lists (e.g. customers) before the table is reloaded. */
    protected void reloadLookups() throws SQLException {
    }

    // ------------------------------------------------------------------
    // Helpers for the subclasses
    // ------------------------------------------------------------------

    /** Adds "label: field" to the form on the right. */
    protected void addFormRow(String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = formRow++;
        c.insets = new Insets(5, 0, 5, 8);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        form.add(Ui.label(label), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 0);
        form.add(field, c);
    }

    /** Throws if the user has not clicked a table row yet. */
    protected void requireSelection() {
        if (selectedIndex < 0) {
            throw new IllegalArgumentException("Select a row from the table first.");
        }
    }

    /** Must be called at the end of every subclass constructor. */
    protected void finishLayout() {
        JButton addBtn = Ui.button("Add", Ui.SUCCESS);
        JButton updateBtn = Ui.button("Update", Ui.ACCENT);
        JButton deleteBtn = Ui.button("Delete", Ui.DANGER);
        JButton clearBtn = Ui.button("Clear", Ui.GREY);

        JPanel buttons = new JPanel(new GridLayout(2, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(deleteBtn);
        buttons.add(clearBtn);

        message.setFont(Ui.BOLD);
        message.setForeground(Ui.SUCCESS);

        form.setOpaque(false);
        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(buttons, BorderLayout.NORTH);
        south.add(message, BorderLayout.SOUTH);

        JLabel formTitle = new JLabel("Details");
        formTitle.setFont(Ui.BOLD.deriveFont(15f));
        formTitle.setForeground(Ui.PRIMARY);

        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(Ui.CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD5DCE6)),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        card.add(formTitle, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        // fixed width, natural height (so every field and button is visible)
        card.setPreferredSize(new Dimension(360, card.getPreferredSize().height));

        JPanel east = new JPanel(new BorderLayout());
        east.setOpaque(false);
        east.add(card, BorderLayout.NORTH);
        add(east, BorderLayout.EAST);

        addBtn.addActionListener(e -> run(() -> {
            onAdd();
            afterChange("Record added successfully.");
        }));
        updateBtn.addActionListener(e -> run(() -> {
            requireSelection();
            onUpdate();
            afterChange("Record updated successfully.");
        }));
        deleteBtn.addActionListener(e -> run(() -> {
            requireSelection();
            if (Ui.confirm(this, "Delete the selected record?\nRelated records will be deleted as well.")) {
                onDelete();
                afterChange("Record deleted.");
            }
        }));
        clearBtn.addActionListener(e -> clearAll());

        refresh();
    }

    // ------------------------------------------------------------------
    // Internal
    // ------------------------------------------------------------------

    private void afterChange(String text) throws SQLException {
        clearAll();
        reloadLookups();
        loadRows(searchField.getText());
        message.setText(text);
    }

    private void clearAll() {
        selectedIndex = -1;
        table.clearSelection();
        clearFields();
        message.setText(" ");
    }

    /** Reloads drop-downs and table. Called on start-up and whenever the tab is opened. */
    @Override
    public void refresh() {
        run(() -> {
            reloadLookups();
            loadRows(searchField.getText());
        });
    }

    /** Runs an action and turns validation / database errors into friendly dialogs. */
    private void run(DbAction action) {
        try {
            action.run();
        } catch (IllegalArgumentException ex) {
            Ui.error(this, ex.getMessage());
        } catch (SQLException ex) {
            Ui.error(this, "Database error: " + ex.getMessage());
        }
    }
}
