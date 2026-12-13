package com.insurex.dao;

import com.insurex.db.Database;
import com.insurex.model.Policy;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** All SQL for the policies table (CRUD). */
public class PolicyDao {

    // READ (JOIN with customers to show the customer's name)
    public List<Policy> findAll(String keyword) throws SQLException {
        String sql = "SELECT p.*, c.name AS customer_name"
                + " FROM policies p JOIN customers c ON c.id = p.customer_id"
                + " WHERE LOWER(c.name) LIKE ? OR LOWER(p.policy_type) LIKE ? OR LOWER(p.status) LIKE ?"
                + " ORDER BY p.id";
        String like = "%" + keyword.trim().toLowerCase() + "%";
        List<Policy> list = new ArrayList<>();
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Policy(
                            rs.getInt("id"),
                            rs.getInt("customer_id"),
                            rs.getString("customer_name"),
                            rs.getString("policy_type"),
                            rs.getDouble("premium"),
                            rs.getDouble("coverage"),
                            rs.getDate("start_date").toLocalDate(),
                            rs.getDate("end_date").toLocalDate(),
                            rs.getString("status")));
                }
            }
        }
        return list;
    }

    // CREATE
    public void insert(Policy p) throws SQLException {
        String sql = "INSERT INTO policies(customer_id, policy_type, premium, coverage, start_date, end_date, status)"
                + " VALUES (?,?,?,?,?,?,?)";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, p.customerId());
            ps.setString(2, p.type());
            ps.setDouble(3, p.premium());
            ps.setDouble(4, p.coverage());
            ps.setDate(5, Date.valueOf(p.startDate()));
            ps.setDate(6, Date.valueOf(p.endDate()));
            ps.setString(7, p.status());
            ps.executeUpdate();
        }
    }

    // UPDATE
    public void update(Policy p) throws SQLException {
        String sql = "UPDATE policies SET customer_id=?, policy_type=?, premium=?, coverage=?,"
                + " start_date=?, end_date=?, status=? WHERE id=?";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, p.customerId());
            ps.setString(2, p.type());
            ps.setDouble(3, p.premium());
            ps.setDouble(4, p.coverage());
            ps.setDate(5, Date.valueOf(p.startDate()));
            ps.setDate(6, Date.valueOf(p.endDate()));
            ps.setString(7, p.status());
            ps.setInt(8, p.id());
            ps.executeUpdate();
        }
    }

    // DELETE
    public void delete(int id) throws SQLException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM policies WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** Number of policies per type, used by the dashboard bar chart. */
    public Map<String, Integer> countByType() throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        try (Connection con = Database.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT policy_type, COUNT(*) AS n FROM policies GROUP BY policy_type ORDER BY policy_type")) {
            while (rs.next()) {
                map.put(rs.getString("policy_type"), rs.getInt("n"));
            }
        }
        return map;
    }

    /**
     * Returns a 2D Object[][] summary matrix grouped by policy type:
     * [Type, Total Policies, Active Policies, Active Coverage, Active Premium].
     */
    public Object[][] summaryMatrix() throws SQLException {
        String sql = "SELECT policy_type, COUNT(*) AS total_count,"
                + " SUM(CASE WHEN status='Active' THEN 1 ELSE 0 END) AS active_count,"
                + " COALESCE(SUM(CASE WHEN status='Active' THEN coverage ELSE 0 END), 0) AS total_coverage,"
                + " COALESCE(SUM(CASE WHEN status='Active' THEN premium ELSE 0 END), 0) AS total_premium"
                + " FROM policies GROUP BY policy_type ORDER BY policy_type";
        List<Object[]> rows = new ArrayList<>();
        try (Connection con = Database.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                rows.add(new Object[]{
                        rs.getString("policy_type"),
                        rs.getInt("total_count"),
                        rs.getInt("active_count"),
                        rs.getDouble("total_coverage"),
                        rs.getDouble("total_premium")
                });
            }
        }
        return rows.toArray(new Object[0][]);
    }
}
