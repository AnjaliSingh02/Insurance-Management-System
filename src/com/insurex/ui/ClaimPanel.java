package com.insurex.ui;

import com.insurex.dao.ClaimDao;
import com.insurex.dao.PolicyDao;
import com.insurex.model.Claim;
import com.insurex.model.Policy;
import com.insurex.service.ActivityLogger;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Claims screen: full CRUD + CSV Import/Export with business rules. */
public class ClaimPanel extends CrudPanel<ClaimPanel.ClaimViewData> {

    public record ClaimViewData(List<Policy> policies, List<Claim> claims) {
    }

    private static final Set<String> VALID_STATUSES = Set.of("Pending", "Approved", "Rejected");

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
    protected ClaimViewData fetchData(String keyword) throws SQLException {
        return new ClaimViewData(policyDao.findAll(""), dao.findAll(keyword));
    }

    @Override
    protected void applyData(ClaimViewData data) {
        Policy previous = (Policy) policy.getSelectedItem();
        policy.removeAllItems();
        for (Policy p : data.policies()) {
            policy.addItem(p);
            if (previous != null && previous.id() == p.id()) {
                policy.setSelectedItem(p);
            }
        }
        rows = data.claims();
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
    protected DbAction prepareAdd() {
        Claim c = readForm(0, true);
        return () -> {
            dao.insert(c);
            ActivityLogger.getInstance().log("CLAIM_ADD", c.policyLabel() + " | INR " + c.amount());
        };
    }

    @Override
    protected DbAction prepareUpdate() {
        Claim c = readForm(rows.get(selectedIndex).id(), false);
        return () -> {
            dao.update(c);
            ActivityLogger.getInstance().log("CLAIM_UPDATE", "CLM-" + c.id() + " | " + c.status());
        };
    }

    @Override
    protected DbAction prepareDelete() {
        Claim target = rows.get(selectedIndex);
        return () -> {
            dao.delete(target.id());
            ActivityLogger.getInstance().log("CLAIM_DELETE", "CLM-" + target.id());
        };
    }

    @Override
    protected String[] csvHeaders() {
        return new String[]{"ID", "PolicyID", "PolicyLabel", "ClaimDate", "Amount", "Reason", "Status"};
    }

    @Override
    protected String[][] rowsToMatrix() {
        String[][] matrix = new String[rows.size()][7];
        for (int i = 0; i < rows.size(); i++) {
            Claim c = rows.get(i);
            matrix[i][0] = String.valueOf(c.id());
            matrix[i][1] = String.valueOf(c.policyId());
            matrix[i][2] = c.policyLabel();
            matrix[i][3] = c.claimDate().toString();
            matrix[i][4] = String.valueOf(c.amount());
            matrix[i][5] = c.reason() == null ? "" : c.reason();
            matrix[i][6] = c.status();
        }
        return matrix;
    }

    @Override
    protected int importCsvRows(List<String[]> parsedRows) throws SQLException {
        List<Policy> existingPolicies = policyDao.findAll("");
        int count = 0;
        for (int i = 0; i < parsedRows.size(); i++) {
            String[] cols = parsedRows.get(i);
            if (cols.length < 7) {
                throw new IllegalArgumentException("Claim CSV row " + (i + 2) + " must have 7 columns.");
            }
            int policyId;
            try {
                policyId = Integer.parseInt(cols[1].trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid PolicyID at CSV row " + (i + 2) + ".");
            }
            final int csvRow = i + 2;
            Policy p = existingPolicies.stream()
                    .filter(pol -> pol.id() == policyId)
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "PolicyID " + policyId + " not found (CSV row " + csvRow + ")."));

            double amt = Validator.positive(cols[4], "Claim amount");
            if (amt > p.coverage()) {
                throw new IllegalArgumentException("Claim amount exceeds coverage at CSV row " + (i + 2) + ".");
            }
            if (!"Active".equals(p.status())) {
                throw new IllegalArgumentException("Policy POL-" + policyId + " is not Active (CSV row " + (i + 2) + ").");
            }
            String clStatus = Validator.text(cols[6], "Status");
            if (!VALID_STATUSES.contains(clStatus)) {
                throw new IllegalArgumentException("Invalid claim status '" + clStatus + "' at CSV row " + (i + 2) + ".");
            }
            Claim c = new Claim(0, policyId, p.toString(),
                    Validator.date(cols[3], "Claim date"),
                    amt,
                    Validator.text(cols[5], "Reason"),
                    clStatus);
            dao.insert(c);
            count++;
        }
        return count;
    }

    @Override
    protected String defaultCsvFileName() {
        return "claims.csv";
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
