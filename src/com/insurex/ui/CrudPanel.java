package com.insurex.ui;

import com.insurex.service.ActivityLogger;
import com.insurex.service.CsvService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Generic abstract base class for Customers, Policies and Claims screens.
 *
 * Implements the Template Method pattern, executes database and CSV I/O
 * off the Event Dispatch Thread using SwingWorker, and stages tabular CSV
 * export data using a 2D String[][] matrix.
 */
public abstract class CrudPanel<D> extends JPanel implements Refreshable {

    /** Database operation executed inside a background SwingWorker. */
    protected interface DbAction {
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
    private volatile SwingWorker<?, ?> lastWorker;

    protected CrudPanel(String title, String[] columns) {
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        setBackground(Ui.BG);

        // ---- top bar: title + search + CSV actions ----
        JLabel heading = new JLabel(title);
        heading.setFont(Ui.TITLE);
        heading.setForeground(Ui.PRIMARY);

        JButton searchBtn = Ui.button("Search", Ui.ACCENT);
        JButton showAllBtn = Ui.button("Show All", Ui.GREY);
        JButton exportBtn = Ui.button("Export CSV", Ui.PRIMARY);
        JButton importBtn = Ui.button("Import CSV", new Color(0x16A085));
        searchField.setPreferredSize(new Dimension(200, 32));
        searchField.setToolTipText("Type a keyword and press Enter");

        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchBox.setOpaque(false);
        searchBox.add(searchField);
        searchBox.add(searchBtn);
        searchBox.add(showAllBtn);
        searchBox.add(exportBtn);
        searchBox.add(importBtn);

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
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int viewRow = table.getSelectedRow();
                if (viewRow >= 0) {
                    selectedIndex = table.convertRowIndexToModel(viewRow);
                    fillForm(selectedIndex);
                } else {
                    selectedIndex = -1;
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(0xD5DCE6)));
        add(scroll, BorderLayout.CENTER);

        // ---- search & CSV actions ----
        searchBtn.addActionListener(e -> reloadAsync(searchField.getText(), null));
        searchField.addActionListener(e -> reloadAsync(searchField.getText(), null));
        showAllBtn.addActionListener(e -> {
            searchField.setText("");
            reloadAsync("", null);
        });
        exportBtn.addActionListener(e -> exportCsvFlow());
        importBtn.addActionListener(e -> importCsvFlow());
    }

    // ------------------------------------------------------------------
    // Template methods implemented by subclasses
    // ------------------------------------------------------------------

    /** Queries the database off the EDT and returns an immutable snapshot for applyData(). */
    protected abstract D fetchData(String keyword) throws SQLException;

    /** Applies fetched data to Swing components on the EDT. */
    protected abstract void applyData(D data);

    /** Validates form inputs on EDT and returns the DB write action to run off EDT. */
    protected abstract DbAction prepareAdd();

    /** Validates form inputs on EDT and returns the DB update action to run off EDT. */
    protected abstract DbAction prepareUpdate();

    /** Returns the DB delete action for the selected row to run off EDT. */
    protected abstract DbAction prepareDelete();

    /** Copies the selected table row into the form fields. */
    protected abstract void fillForm(int modelRow);

    /** Empties the form fields. */
    protected abstract void clearFields();

    /** Column headers for CSV export. */
    protected abstract String[] csvHeaders();

    /** Stages current rows into a 2D String[][] matrix for CSV export. */
    protected abstract String[][] rowsToMatrix();

    /** Validates and inserts parsed CSV rows into H2 inside a background SwingWorker. */
    protected abstract int importCsvRows(List<String[]> parsedRows) throws SQLException;

    /** Suggested filename for JFileChooser CSV export. */
    protected abstract String defaultCsvFileName();

    // ------------------------------------------------------------------
    // Helpers for subclasses
    // ------------------------------------------------------------------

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

    protected void requireSelection() {
        if (selectedIndex < 0) {
            throw new IllegalArgumentException("Select a row from the table first.");
        }
    }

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
        card.setPreferredSize(new Dimension(360, card.getPreferredSize().height));

        JPanel east = new JPanel(new BorderLayout());
        east.setOpaque(false);
        east.add(card, BorderLayout.NORTH);
        add(east, BorderLayout.EAST);

        addBtn.addActionListener(e -> executeMutation(() -> prepareAdd(), "Record added successfully."));
        updateBtn.addActionListener(e -> executeMutation(() -> {
            requireSelection();
            return prepareUpdate();
        }, "Record updated successfully."));
        deleteBtn.addActionListener(e -> {
            try {
                requireSelection();
                if (Ui.confirm(this, "Delete the selected record?\nRelated records will be deleted as well.")) {
                    DbAction action = prepareDelete();
                    runMutationWorker(action, "Record deleted.");
                }
            } catch (IllegalArgumentException ex) {
                Ui.error(this, ex.getMessage());
            }
        });
        clearBtn.addActionListener(e -> clearAll());

        refresh();
    }

    // ------------------------------------------------------------------
    // Background execution (SwingWorker) & CSV flows
    // ------------------------------------------------------------------

    private void executeMutation(Callable<DbAction> preparer, String successText) {
        try {
            DbAction action = preparer.call();
            runMutationWorker(action, successText);
        } catch (IllegalArgumentException ex) {
            Ui.error(this, ex.getMessage());
        } catch (Exception ex) {
            Ui.error(this, ex.getMessage());
        }
    }

    private void runMutationWorker(DbAction action, String successText) {
        String keyword = searchField.getText();
        message.setText("Saving...");
        runWorker(() -> {
            action.run();
            return fetchData(keyword);
        }, data -> {
            clearAll();
            applyData(data);
            message.setText(successText);
        });
    }

    private void reloadAsync(String keyword, String statusMessage) {
        selectedIndex = -1;
        table.clearSelection();
        runWorker(() -> fetchData(keyword), data -> {
            selectedIndex = -1;
            table.clearSelection();
            applyData(data);
            if (statusMessage != null) {
                message.setText(statusMessage);
            }
        });
    }

    private void exportCsvFlow() {
        JFileChooser chooser = csvChooser(defaultCsvFileName());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = ensureCsvExtension(chooser.getSelectedFile());
        String[] headers = csvHeaders();
        String[][] matrix = rowsToMatrix();
        message.setText("Exporting CSV...");

        runWorker(() -> {
            int count = CsvService.exportCsv(file, headers, matrix);
            ActivityLogger.getInstance().log("CSV_EXPORT", count + " rows -> " + file.getName());
            return count;
        }, count -> message.setText("Exported " + count + " row(s) to " + file.getName()));
    }

    private void importCsvFlow() {
        JFileChooser chooser = csvChooser(defaultCsvFileName());
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        String keyword = searchField.getText();
        message.setText("Importing CSV...");

        runWorker(() -> {
            List<String[]> parsed = CsvService.readCsv(file);
            int imported = importCsvRows(parsed);
            ActivityLogger.getInstance().log("CSV_IMPORT", imported + " rows <- " + file.getName());
            D refreshed = fetchData(keyword);
            return new ImportResult<>(imported, refreshed);
        }, result -> {
            clearAll();
            applyData(result.data());
            message.setText("Imported " + result.count() + " row(s) from " + file.getName());
        });
    }

    private record ImportResult<D>(int count, D data) {
    }

    private JFileChooser csvChooser(String defaultName) {
        File dir = new File("data");
        JFileChooser chooser = new JFileChooser(dir.exists() ? dir : new File("."));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        chooser.setSelectedFile(new File(dir.exists() ? dir : new File("."), defaultName));
        return chooser;
    }

    private static File ensureCsvExtension(File file) {
        return file.getName().toLowerCase().endsWith(".csv")
                ? file
                : new File(file.getParentFile(), file.getName() + ".csv");
    }

    private <R> void runWorker(Callable<R> backgroundTask, Consumer<R> onSuccess) {
        SwingWorker<R, Void> worker = new SwingWorker<>() {
            @Override
            protected R doInBackground() throws Exception {
                return backgroundTask.call();
            }

            @Override
            protected void done() {
                try {
                    R result = get();
                    onSuccess.accept(result);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    message.setText(" ");
                    if (cause instanceof IllegalArgumentException) {
                        Ui.error(CrudPanel.this, cause.getMessage());
                    } else if (cause instanceof SQLException) {
                        Ui.error(CrudPanel.this, "Database error: " + cause.getMessage());
                    } else {
                        Ui.error(CrudPanel.this, "Operation failed: " + cause.getMessage());
                    }
                }
            }
        };
        lastWorker = worker;
        worker.execute();
    }

    private void clearAll() {
        selectedIndex = -1;
        table.clearSelection();
        clearFields();
        message.setText(" ");
    }

    /** Reloads drop-downs and table off the EDT. */
    @Override
    public void refresh() {
        reloadAsync(searchField.getText(), null);
    }

    /** Blocks until the latest SwingWorker finishes (used by tests). */
    public void awaitWorker() throws Exception {
        SwingWorker<?, ?> w = lastWorker;
        if (w != null && !w.isDone()) {
            w.get();
        }
    }
}
