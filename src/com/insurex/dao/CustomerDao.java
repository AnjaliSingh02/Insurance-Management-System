package com.insurex.dao;

import com.insurex.db.Database;
import com.insurex.model.Customer;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data Access Object: all SQL for the customers table lives here (CRUD). */
public class CustomerDao {

    // READ (with optional search)
    public List<Customer> findAll(String keyword) throws SQLException {
        String sql = "SELECT * FROM customers"
                + " WHERE LOWER(name) LIKE ? OR phone LIKE ? OR LOWER(email) LIKE ?"
                + " ORDER BY id";
        String like = "%" + keyword.trim().toLowerCase() + "%";
        List<Customer> list = new ArrayList<>();
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Customer(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("phone"),
                            rs.getString("email"),
                            rs.getString("address"),
                            rs.getDate("dob").toLocalDate()));
                }
            }
        }
        return list;
    }

    // CREATE
    public void insert(Customer c) throws SQLException {
        String sql = "INSERT INTO customers(name, phone, email, address, dob) VALUES (?,?,?,?,?)";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.name());
            ps.setString(2, c.phone());
            ps.setString(3, c.email());
            ps.setString(4, c.address());
            ps.setDate(5, Date.valueOf(c.dob()));
            ps.executeUpdate();
        }
    }

    // UPDATE
    public void update(Customer c) throws SQLException {
        String sql = "UPDATE customers SET name=?, phone=?, email=?, address=?, dob=? WHERE id=?";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.name());
            ps.setString(2, c.phone());
            ps.setString(3, c.email());
            ps.setString(4, c.address());
            ps.setDate(5, Date.valueOf(c.dob()));
            ps.setInt(6, c.id());
            ps.executeUpdate();
        }
    }

    // DELETE (policies and claims of the customer are deleted too: ON DELETE CASCADE)
    public void delete(int id) throws SQLException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM customers WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
