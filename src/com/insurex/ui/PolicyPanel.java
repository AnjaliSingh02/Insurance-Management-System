package com.insurex.ui;

import com.insurex.dao.CustomerDao;
import com.insurex.dao.PolicyDao;
import com.insurex.model.Customer;
import com.insurex.model.Policy;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Policies screen: full CRUD for the policies table. */
public class PolicyPanel extends CrudPanel {

    private final PolicyDao dao = new PolicyDao();
    private final CustomerDao customerDao = new CustomerDao();
    private List<Policy> rows = new ArrayList<>();

    private final JComboBox<Customer> customer = new JComboBox<>();
    private final JComboBox<String> type =
            Ui.combo(new String[]{"Life", "Health", "Vehicle", "Home", "Travel"});
    private final JTextField premium = Ui.textField();
    private final JTextField coverage = Ui.textField();
    private final JTextField start = Ui.textField();
    private final JTextField end = Ui.textField();
    private final JComboBox<String> status =
            Ui.combo(new String[]{"Active", "Expired", "Cancelled"});

    public PolicyPanel() {
        super("Policies", new String[]{"ID", "Customer", "Type", "Premium", "Coverage",
                "Start Date", "End Date", "Status"});
        customer.setFont(Ui.FONT);
        customer.setBackground(java.awt.Color.WHITE);
        customer.setPreferredSize(new java.awt.Dimension(180, 30));

        addFormRow("Customer *", customer);
        addFormRow("Policy type *", type);
        addFormRow("Premium (INR) *", premium);
        addFormRow("Coverage (INR) *", coverage);
        addFormRow("Start (yyyy-MM-dd) *", start);
        addFormRow("End (yyyy-MM-dd) *", end);
        addFormRow("Status *", status);
        finishLayout();
    }

    @Override
    protected void reloadLookups() throws SQLException {
        Customer previous = (Customer) customer.getSelectedItem();
        customer.removeAllItems();
        for (Customer c : customerDao.findAll("")) {
            customer.addItem(c);
            if (previous != null && previous.id() == c.id()) {
                customer.setSelectedItem(c);
            }
        }
    }

    @Override
    protected void loadRows(String keyword) throws SQLException {
        rows = dao.findAll(keyword);
        model.setRowCount(0);
        for (Policy p : rows) {
            model.addRow(new Object[]{p.id(), p.customerName(), p.type(), p.premium(), p.coverage(),
                    p.startDate().toString(), p.endDate().toString(), p.status()});
        }
    }

    private Policy readForm(int id) {
        Customer c = (Customer) customer.getSelectedItem();
        if (c == null) {
            throw new IllegalArgumentException("Add a customer first, then create the policy.");
        }
        LocalDate from = Validator.date(start.getText(), "Start date");
        LocalDate to = Validator.date(end.getText(), "End date");
        if (!to.isAfter(from)) {
            throw new IllegalArgumentException("End date must be after the start date.");
        }
        return new Policy(id, c.id(), c.name(),
                (String) type.getSelectedItem(),
                Validator.positive(premium.getText(), "Premium"),
                Validator.positive(coverage.getText(), "Coverage"),
                from, to,
                (String) status.getSelectedItem());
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
        Policy p = rows.get(modelRow);
        for (int i = 0; i < customer.getItemCount(); i++) {
            if (customer.getItemAt(i).id() == p.customerId()) {
                customer.setSelectedIndex(i);
                break;
            }
        }
        type.setSelectedItem(p.type());
        premium.setText(String.valueOf(p.premium()));
        coverage.setText(String.valueOf(p.coverage()));
        start.setText(p.startDate().toString());
        end.setText(p.endDate().toString());
        status.setSelectedItem(p.status());
    }

    @Override
    protected void clearFields() {
        premium.setText("");
        coverage.setText("");
        start.setText("");
        end.setText("");
        type.setSelectedIndex(0);
        status.setSelectedIndex(0);
    }
}
