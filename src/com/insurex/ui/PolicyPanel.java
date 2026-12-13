package com.insurex.ui;

import com.insurex.dao.CustomerDao;
import com.insurex.dao.PolicyDao;
import com.insurex.model.Customer;
import com.insurex.model.Policy;
import com.insurex.service.ActivityLogger;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Policies screen: full CRUD + CSV Import/Export for the policies table. */
public class PolicyPanel extends CrudPanel<PolicyPanel.PolicyViewData> {

    public record PolicyViewData(List<Customer> customers, List<Policy> policies) {
    }

    private static final Set<String> VALID_TYPES = Set.of("Life", "Health", "Vehicle", "Home", "Travel");
    private static final Set<String> VALID_STATUSES = Set.of("Active", "Expired", "Cancelled");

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
    protected PolicyViewData fetchData(String keyword) throws SQLException {
        return new PolicyViewData(customerDao.findAll(""), dao.findAll(keyword));
    }

    @Override
    protected void applyData(PolicyViewData data) {
        Customer previous = (Customer) customer.getSelectedItem();
        customer.removeAllItems();
        for (Customer c : data.customers()) {
            customer.addItem(c);
            if (previous != null && previous.id() == c.id()) {
                customer.setSelectedItem(c);
            }
        }
        rows = data.policies();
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
    protected DbAction prepareAdd() {
        Policy p = readForm(0);
        return () -> {
            dao.insert(p);
            ActivityLogger.getInstance().log("POLICY_ADD", p.customerName() + " | " + p.type());
        };
    }

    @Override
    protected DbAction prepareUpdate() {
        Policy p = readForm(rows.get(selectedIndex).id());
        return () -> {
            dao.update(p);
            ActivityLogger.getInstance().log("POLICY_UPDATE", "POL-" + p.id() + " | " + p.status());
        };
    }

    @Override
    protected DbAction prepareDelete() {
        Policy target = rows.get(selectedIndex);
        return () -> {
            dao.delete(target.id());
            ActivityLogger.getInstance().log("POLICY_DELETE", "POL-" + target.id());
        };
    }

    @Override
    protected String[] csvHeaders() {
        return new String[]{"ID", "CustomerID", "CustomerName", "Type", "Premium", "Coverage",
                "StartDate", "EndDate", "Status"};
    }

    @Override
    protected String[][] rowsToMatrix() {
        String[][] matrix = new String[rows.size()][9];
        for (int i = 0; i < rows.size(); i++) {
            Policy p = rows.get(i);
            matrix[i][0] = String.valueOf(p.id());
            matrix[i][1] = String.valueOf(p.customerId());
            matrix[i][2] = p.customerName();
            matrix[i][3] = p.type();
            matrix[i][4] = String.valueOf(p.premium());
            matrix[i][5] = String.valueOf(p.coverage());
            matrix[i][6] = p.startDate().toString();
            matrix[i][7] = p.endDate().toString();
            matrix[i][8] = p.status();
        }
        return matrix;
    }

    @Override
    protected int importCsvRows(List<String[]> parsedRows) throws SQLException {
        List<Customer> existingCustomers = customerDao.findAll("");
        int count = 0;
        for (int i = 0; i < parsedRows.size(); i++) {
            String[] cols = parsedRows.get(i);
            if (cols.length < 9) {
                throw new IllegalArgumentException("Policy CSV row " + (i + 2) + " must have 9 columns.");
            }
            int customerId;
            try {
                customerId = Integer.parseInt(cols[1].trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid CustomerID at CSV row " + (i + 2) + ".");
            }
            boolean exists = existingCustomers.stream().anyMatch(c -> c.id() == customerId);
            if (!exists) {
                throw new IllegalArgumentException("CustomerID " + customerId + " not found (CSV row " + (i + 2) + ").");
            }
            String polType = Validator.text(cols[3], "Policy type");
            if (!VALID_TYPES.contains(polType)) {
                throw new IllegalArgumentException("Invalid policy type '" + polType + "' at CSV row " + (i + 2) + ".");
            }
            String polStatus = Validator.text(cols[8], "Status");
            if (!VALID_STATUSES.contains(polStatus)) {
                throw new IllegalArgumentException("Invalid status '" + polStatus + "' at CSV row " + (i + 2) + ".");
            }
            LocalDate from = Validator.date(cols[6], "Start date");
            LocalDate to = Validator.date(cols[7], "End date");
            if (!to.isAfter(from)) {
                throw new IllegalArgumentException("End date must be after start date at CSV row " + (i + 2) + ".");
            }
            Policy p = new Policy(0, customerId, cols[2], polType,
                    Validator.positive(cols[4], "Premium"),
                    Validator.positive(cols[5], "Coverage"),
                    from, to, polStatus);
            dao.insert(p);
            count++;
        }
        return count;
    }

    @Override
    protected String defaultCsvFileName() {
        return "policies.csv";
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
