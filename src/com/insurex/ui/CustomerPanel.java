package com.insurex.ui;

import com.insurex.dao.CustomerDao;
import com.insurex.model.Customer;

import javax.swing.JTextField;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Customers screen: full CRUD for the customers table. */
public class CustomerPanel extends CrudPanel {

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
    protected void loadRows(String keyword) throws SQLException {
        rows = dao.findAll(keyword);
        model.setRowCount(0);
        for (Customer c : rows) {
            model.addRow(new Object[]{c.id(), c.name(), c.phone(), c.email(), c.address(), c.dob().toString()});
        }
    }

    /** Validates the form and builds a Customer object from it. */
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
    protected void onAdd() throws SQLException {
        dao.insert(readForm(0));
    }

    @Override
    protected void onUpdate() throws SQLException {
        dao.update(readForm(rows.get(selectedIndex).id()));
    }

    @Override
    protected void onDelete() throws SQLException {
        dao.delete(rows.get(selectedIndex).id());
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
