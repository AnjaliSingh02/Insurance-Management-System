package com.insurex.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Central JDBC helper.
 *
 * Uses the H2 embedded database, so NO separate database server has to be
 * installed. The data is stored in the ./data folder next to the project and
 * is kept between runs.
 */
public final class Database {

    // jdbc:h2:file:<path>  -> database stored in files on disk
    private static final String URL = "jdbc:h2:file:./data/insurex";
    private static final String USER = "sa";
    private static final String PASSWORD = "";

    private Database() {
    }

    /** Opens a new JDBC connection. Always use it inside try-with-resources. */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /** Creates the tables (if missing) and inserts sample data on first run. */
    public static void init() throws SQLException {
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("H2 driver not found. Make sure lib/h2.jar is on the classpath.", e);
        }

        try (Connection con = getConnection(); Statement st = con.createStatement()) {

            st.execute("CREATE TABLE IF NOT EXISTS customers ("
                    + " id INT AUTO_INCREMENT PRIMARY KEY,"
                    + " name VARCHAR(100) NOT NULL,"
                    + " phone VARCHAR(15) NOT NULL,"
                    + " email VARCHAR(100) NOT NULL,"
                    + " address VARCHAR(200),"
                    + " dob DATE NOT NULL)");

            st.execute("CREATE TABLE IF NOT EXISTS policies ("
                    + " id INT AUTO_INCREMENT PRIMARY KEY,"
                    + " customer_id INT NOT NULL,"
                    + " policy_type VARCHAR(30) NOT NULL,"
                    + " premium DECIMAL(12,2) NOT NULL,"
                    + " coverage DECIMAL(14,2) NOT NULL,"
                    + " start_date DATE NOT NULL,"
                    + " end_date DATE NOT NULL,"
                    + " status VARCHAR(20) NOT NULL,"
                    + " FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE)");

            st.execute("CREATE TABLE IF NOT EXISTS claims ("
                    + " id INT AUTO_INCREMENT PRIMARY KEY,"
                    + " policy_id INT NOT NULL,"
                    + " claim_date DATE NOT NULL,"
                    + " amount DECIMAL(14,2) NOT NULL,"
                    + " reason VARCHAR(250),"
                    + " status VARCHAR(20) NOT NULL,"
                    + " FOREIGN KEY (policy_id) REFERENCES policies(id) ON DELETE CASCADE)");

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM customers")) {
                rs.next();
                if (rs.getInt(1) == 0) {
                    insertSampleData(st);
                }
            }
        }
    }

    private static void insertSampleData(Statement st) throws SQLException {
        st.execute("INSERT INTO customers(name, phone, email, address, dob) VALUES"
                + " ('Rahul Sharma', '9876543210', 'rahul.sharma@example.com', 'Model Town, Ludhiana', '1990-05-14'),"
                + " ('Priya Verma', '9812345678', 'priya.verma@example.com', 'Sarabha Nagar, Ludhiana', '1988-11-02'),"
                + " ('Amit Singh', '9988776655', 'amit.singh@example.com', 'Sector 17, Chandigarh', '1995-03-21'),"
                + " ('Neha Gupta', '9123456780', 'neha.gupta@example.com', 'Civil Lines, Jalandhar', '1992-08-30')");

        st.execute("INSERT INTO policies(customer_id, policy_type, premium, coverage, start_date, end_date, status) VALUES"
                + " (1, 'Health',  12000,  500000, '2026-01-01', '2027-01-01', 'Active'),"
                + " (1, 'Vehicle',  8500,  300000, '2026-03-15', '2027-03-15', 'Active'),"
                + " (2, 'Life',    25000, 2000000, '2025-06-01', '2035-06-01', 'Active'),"
                + " (3, 'Home',     6000, 1000000, '2025-01-10', '2026-01-10', 'Expired'),"
                + " (4, 'Travel',   2500,  200000, '2026-11-01', '2026-12-01', 'Active')");

        st.execute("INSERT INTO claims(policy_id, claim_date, amount, reason, status) VALUES"
                + " (1, '2026-06-12', 45000, 'Hospitalisation expenses', 'Approved'),"
                + " (2, '2026-09-03', 18000, 'Minor accident repair', 'Pending'),"
                + " (4, '2025-12-20', 30000, 'Water damage', 'Rejected')");
    }

    /** Runs a query that returns one number (COUNT, SUM ...). Used by the dashboard. */
    public static double scalar(String sql) throws SQLException {
        try (Connection con = getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }
}
