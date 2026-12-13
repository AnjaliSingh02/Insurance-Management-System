package com.insurex.dao;

import com.insurex.db.Database;
import com.insurex.model.Claim;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** All SQL for the claims table (CRUD). */
public class ClaimDao {

    // READ (JOIN policies and customers to build a readable policy label)
    public List<Claim> findAll(String keyword) throws SQLException {
        String sql = "SELECT cl.*, p.policy_type, c.name AS customer_name"
                + " FROM claims cl"
                + " JOIN policies p ON p.id = cl.policy_id"
                + " JOIN customers c ON c.id = p.customer_id"
                + " WHERE LOWER(c.name) LIKE ? OR LOWER(cl.status) LIKE ? OR LOWER(cl.reason) LIKE ?"
                + " ORDER BY cl.id";
        String like = "%" + keyword.trim().toLowerCase() + "%";
        List<Claim> list = new ArrayList<>();
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int policyId = rs.getInt("policy_id");
                    String label = "POL-" + policyId + " | " + rs.getString("customer_name")
                            + " | " + rs.getString("policy_type");
                    list.add(new Claim(
                            rs.getInt("id"),
                            policyId,
                            label,
                            rs.getDate("claim_date").toLocalDate(),
                            rs.getDouble("amount"),
                            rs.getString("reason"),
                            rs.getString("status")));
                }
            }
        }
        return list;
    }

    // CREATE
    public void insert(Claim c) throws SQLException {
        String sql = "INSERT INTO claims(policy_id, claim_date, amount, reason, status) VALUES (?,?,?,?,?)";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, c.policyId());
            ps.setDate(2, Date.valueOf(c.claimDate()));
            ps.setDouble(3, c.amount());
            ps.setString(4, c.reason());
            ps.setString(5, c.status());
            ps.executeUpdate();
        }
    }

    // UPDATE
    public void update(Claim c) throws SQLException {
        String sql = "UPDATE claims SET policy_id=?, claim_date=?, amount=?, reason=?, status=? WHERE id=?";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, c.policyId());
            ps.setDate(2, Date.valueOf(c.claimDate()));
            ps.setDouble(3, c.amount());
            ps.setString(4, c.reason());
            ps.setString(5, c.status());
            ps.setInt(6, c.id());
            ps.executeUpdate();
        }
    }

    // DELETE
    public void delete(int id) throws SQLException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM claims WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
