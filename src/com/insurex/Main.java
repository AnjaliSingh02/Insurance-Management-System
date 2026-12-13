package com.insurex;

import com.insurex.db.Database;
import com.insurex.ui.MainFrame;
import com.insurex.ui.Ui;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.sql.SQLException;

/** Entry point. Run this class to start the application. */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Database.init();                 // create tables + sample data if needed
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(null,
                        "Could not start the database:\n" + e.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            Ui.applyGlobalFont();
            new MainFrame().setVisible(true);
        });
    }
}
