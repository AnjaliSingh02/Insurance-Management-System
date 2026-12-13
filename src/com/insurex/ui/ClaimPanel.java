package com.insurex.ui;

import com.insurex.dao.ClaimDao;
import com.insurex.dao.PolicyDao;
import com.insurex.model.Claim;
import com.insurex.model.Policy;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Claims screen: full CRUD for the claims table, with business rules. */
public class ClaimPanel extends CrudPanel {

    private final ClaimDao dao = new ClaimDao();
    private final PolicyDao policyDao = new PolicyDao();
    private List<Claim> rows = new ArrayList<>();

    private final JComboBox<Policy> policy = new JComboBox<>();
    private final JTextField claimDate = Ui.textField();
    private final JTextField amount = Ui.textField();
    private final JTextField reason = Ui.textField();
    private final JComboBox<String> status =
            Ui.combo(new String[]{"Pending", "Approved", "Rejected"});

    public ClaimPanel() {
        super("Claims", new String[]{"ID", "Policy", "Claim Date", "Amount", "Reason", "Status"});
        policy.setFont(Ui.FONT);
        policy.setBackground(java.awt.Color.WHITE);
        policy.setPreferredSize(new java.awt.Dimension(180, 30));
        claimDate.setText(LocalDate.now().toString());

        addFormRow("Policy *", policy);
        addFormRow("Claim date *", claimDate);
        addFormRow("Amount (INR) *", amount);
        addFormRow("Reason *", reason);
        addFormRow("Status *", status);
        finishLayout();
    }

    @Override
    protected void reloadLookups() throws SQLException {
        Policy previous = (Policy) policy.getSelectedItem();
        policy.removeAllItems();
        for (Policy p : policyDao.findAll("")) {
            policy.addItem(p);
            if (previous != null && previous.id() == p.id()) {
                policy.setSelectedItem(p);
            }
        }
    }

    @Override
    protected void loadRows(String keyword) throws SQLException {
        rows = dao.findAll(keyword);
        model.setRowCount(0);
        for (Claim c : rows) {
            model.addRow(new Object[]{c.id(), c.policyLabel(), c.claimDate().toString(),
                    c.amount(), c.reason(), c.status()});
        }
    }

    private Claim readForm(int id, boolean isNew) {
        Policy p = (Policy) policy.getSelectedItem();
        if (p == null) {
            throw new IllegalArgumentException("Create a policy first, then file the claim.");
        }
        double amt = Validator.positive(amount.getText(), "Claim amount");
        // Business rules
        if (amt > p.coverage()) {
            throw new IllegalArgumentException(String.format(
                    "Claim amount cannot be more than the policy coverage (%,.2f).", p.coverage()));
        }
        if (isNew && !"Active".equals(p.status())) {
            throw new IllegalArgumentException("Claims can only be filed against an Active policy.");
        }
        return new Claim(id, p.id(), p.toString(),
                Validator.date(claimDate.getText(), "Claim date"),
                amt,
                Validator.text(reason.getText(), "Reason"),
                (String) status.getSelectedItem());
    }

    @Override
    protected void onAdd() throws SQLException {
        dao.insert(readForm(0, true));
    }

    @Override
    protected void onUpdate() throws SQLException {
        dao.update(readForm(rows.get(selectedIndex).id(), false));
    }

    @Override
    protected void onDelete() throws SQLException {
        dao.delete(rows.get(selectedIndex).id());
    }

    @Override
    protected void fillForm(int modelRow) {
        Claim c = rows.get(modelRow);
        for (int i = 0; i < policy.getItemCount(); i++) {
            if (policy.getItemAt(i).id() == c.policyId()) {
                policy.setSelectedIndex(i);
                break;
            }
        }
        claimDate.setText(c.claimDate().toString());
        amount.setText(String.valueOf(c.amount()));
        reason.setText(c.reason());
        status.setSelectedItem(c.status());
    }

    @Override
    protected void clearFields() {
        claimDate.setText(LocalDate.now().toString());
        amount.setText("");
        reason.setText("");
        status.setSelectedIndex(0);
    }
}
