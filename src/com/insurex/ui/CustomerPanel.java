package com.insurex.ui;

import com.insurex.dao.CustomerDao;
import com.insurex.model.Customer;
import com.insurex.service.ActivityLogger;

import javax.swing.JTextField;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Customers screen: full CRUD + CSV Import/Export for the customers table. */
public class CustomerPanel extends CrudPanel<List<Customer>> {

    private final CustomerDao dao = new CustomerDao();
    private List<Customer> rows = new ArrayList<>();

    private final JTextField name = Ui.textField();
    private final JTextField phone = Ui.textField();
    private final JTextField email = Ui.textField();
    private final JTextField address = Ui.textField();
    private final JTextField dob = Ui.textField();

    public CustomerPanel() {
        super("Customers", new String[]{"ID", "Name", "Phone", "Email", "Address", "Date of Birth"});
        dob.setToolTipText("Format: yyyy-MM-dd, e.g. 1995-03-21");
        addFormRow("Full name *", name);
        addFormRow("Phone *", phone);
        addFormRow("Email *", email);
        addFormRow("Address", address);
        addFormRow("DOB (yyyy-MM-dd) *", dob);
        finishLayout();
    }

    @Override
    protected List<Customer> fetchData(String keyword) throws SQLException {
        return dao.findAll(keyword);
    }

    @Override
    protected void applyData(List<Customer> data) {
        rows = data;
        model.setRowCount(0);
        for (Customer c : rows) {
            model.addRow(new Object[]{c.id(), c.name(), c.phone(), c.email(), c.address(), c.dob().toString()});
        }
    }

    private Customer readForm(int id) {
        LocalDate birth = Validator.date(dob.getText(), "Date of birth");
        if (!birth.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth must be in the past.");
        }
        return new Customer(id,
                Validator.text(name.getText(), "Name"),
                Validator.phone(phone.getText()),
                Validator.email(email.getText()),
                address.getText().trim(),
                birth);
    }

    @Override
    protected DbAction prepareAdd() {
        Customer c = readForm(0);
        return () -> {
            dao.insert(c);
            ActivityLogger.getInstance().log("CUSTOMER_ADD", c.name() + " (" + c.phone() + ")");
        };
    }

    @Override
    protected DbAction prepareUpdate() {
        Customer c = readForm(rows.get(selectedIndex).id());
        return () -> {
            dao.update(c);
            ActivityLogger.getInstance().log("CUSTOMER_UPDATE", "ID=" + c.id() + " " + c.name());
        };
    }

    @Override
    protected DbAction prepareDelete() {
        Customer target = rows.get(selectedIndex);
        return () -> {
            dao.delete(target.id());
            ActivityLogger.getInstance().log("CUSTOMER_DELETE", "ID=" + target.id() + " " + target.name());
        };
    }

    @Override
    protected String[] csvHeaders() {
        return new String[]{"ID", "Name", "Phone", "Email", "Address", "DOB"};
    }

    @Override
    protected String[][] rowsToMatrix() {
        String[][] matrix = new String[rows.size()][6];
        for (int i = 0; i < rows.size(); i++) {
            Customer c = rows.get(i);
            matrix[i][0] = String.valueOf(c.id());
            matrix[i][1] = c.name();
            matrix[i][2] = c.phone();
            matrix[i][3] = c.email();
            matrix[i][4] = c.address() == null ? "" : c.address();
            matrix[i][5] = c.dob().toString();
        }
        return matrix;
    }

    @Override
    protected int importCsvRows(List<String[]> parsedRows) throws SQLException {
        int count = 0;
        for (int i = 0; i < parsedRows.size(); i++) {
            String[] cols = parsedRows.get(i);
            // Support both 6-column exported CSV (ID,Name,...) and 5-column (Name,...)
            int offset = cols.length >= 6 ? 1 : 0;
            if (cols.length < 5) {
                throw new IllegalArgumentException("CSV row " + (i + 2) + " has too few columns.");
            }
            LocalDate birth = Validator.date(cols[offset + 4], "Date of birth (row " + (i + 2) + ")");
            if (!birth.isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("DOB must be in the past at CSV row " + (i + 2) + ".");
            }
            Customer c = new Customer(0,
                    Validator.text(cols[offset], "Name (row " + (i + 2) + ")"),
                    Validator.phone(cols[offset + 1]),
                    Validator.email(cols[offset + 2]),
                    cols[offset + 3] == null ? "" : cols[offset + 3].trim(),
                    birth);
            dao.insert(c);
            count++;
        }
        return count;
    }

    @Override
    protected String defaultCsvFileName() {
        return "customers.csv";
    }

    @Override
    protected void fillForm(int modelRow) {
        Customer c = rows.get(modelRow);
        name.setText(c.name());
        phone.setText(c.phone());
        email.setText(c.email());
        address.setText(c.address());
        dob.setText(c.dob().toString());
    }

    @Override
    protected void clearFields() {
        name.setText("");
        phone.setText("");
        email.setText("");
        address.setText("");
        dob.setText("");
    }
}
