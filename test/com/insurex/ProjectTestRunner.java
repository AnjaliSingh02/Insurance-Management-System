package com.insurex;

import com.insurex.dao.ClaimDao;
import com.insurex.dao.CustomerDao;
import com.insurex.dao.PolicyDao;
import com.insurex.db.Database;
import com.insurex.model.Claim;
import com.insurex.model.Customer;
import com.insurex.model.Policy;
import com.insurex.service.ActivityLogger;
import com.insurex.service.BackupService;
import com.insurex.service.CsvService;
import com.insurex.ui.ClaimPanel;
import com.insurex.ui.CrudPanel;
import com.insurex.ui.CustomerPanel;
import com.insurex.ui.DashboardPanel;
import com.insurex.ui.MainFrame;
import com.insurex.ui.PolicyPanel;
import com.insurex.ui.Ui;
import com.insurex.ui.Validator;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Self-contained unit and integration test runner for InsureX (plain javac/java, no JUnit jar required).
 * Tests CSV I/O (FileReader/FileWriter/StreamTokenizer), binary FileInputStream/FileOutputStream backup,
 * StringBuilder/StringBuffer, 2D arrays, Thread/synchronized/wait-notifyAll concurrency, SwingWorker UI,
 * and H2 JDBC CRUD + business rules.
 */
public class ProjectTestRunner {

    private static int passed = 0;

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
        passed++;
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("FAILED: " + message + " (expected=" + expected + ", actual=" + actual + ")");
        }
        passed++;
    }

    private static void assertThrowsIllegalArg(Runnable action, String message) {
        try {
            action.run();
            throw new AssertionError("FAILED (expected IllegalArgumentException): " + message);
        } catch (IllegalArgumentException expected) {
            passed++;
        }
    }

    public static void main(String[] args) throws Exception {
        Path dbFile = Paths.get("data/insurex.mv.db");
        Path dbBackup = Paths.get("data/insurex.mv.db.test_bak");
        Path auditLog = Paths.get("data/insurex-audit.log");
        boolean hadDb = Files.exists(dbFile);
        boolean hadLog = Files.exists(auditLog);
        if (hadDb) {
            Files.copy(dbFile, dbBackup, StandardCopyOption.REPLACE_EXISTING);
        }

        try {
            testCsvIoAnd2dArray();
            testBinaryBackupStreams();
            testThreadSynchronizationAndWaitNotify();
            testValidatorAndH2Crud();
            testSwingWorkerAndUiIntegration();
            System.out.println("==========================================");
            System.out.println("ALL TESTS PASSED (" + passed + " assertions)");
            System.out.println("==========================================");
        } finally {
            ActivityLogger.getInstance().shutdown();
            if (hadDb) {
                Files.copy(dbBackup, dbFile, StandardCopyOption.REPLACE_EXISTING);
                Files.deleteIfExists(dbBackup);
            }
            if (!hadLog) {
                Files.deleteIfExists(auditLog);
            }
        }
    }

    /** 1. Tests StringBuilder, String[][] 2D matrix, FileWriter/FileReader, and StreamTokenizer. */
    private static void testCsvIoAnd2dArray() throws Exception {
        Path tempCsv = Files.createTempFile("insurex-test-", ".csv");
        try {
            String[] headers = {"ID", "Name", "Phone", "Email", "Address", "DOB"};
            String[][] matrix = {
                    {"1", "Rahul Sharma", "9876543210", "rahul.sharma@example.com", "Model Town, Ludhiana", "1990-05-14"},
                    {"2", "Asha Verma", "9811122233", "asha+test@example.com", "", "1995-12-01"}
            };
            int exported = CsvService.exportCsv(tempCsv.toFile(), headers, matrix);
            assertEquals(2, exported, "CSV export count");

            List<String[]> parsed = CsvService.readCsv(tempCsv.toFile());
            assertEquals(2, parsed.size(), "CSV read row count");
            assertEquals("Rahul Sharma", parsed.get(0)[1], "CSV parsed name");
            assertEquals("Model Town, Ludhiana", parsed.get(0)[4], "StreamTokenizer quoted comma preserved");
            assertEquals("1990-05-14", parsed.get(0)[5], "StreamTokenizer date preserved");
            assertEquals("asha+test@example.com", parsed.get(1)[3], "StreamTokenizer email preserved");
            assertEquals("", parsed.get(1)[4], "StreamTokenizer empty cell preserved");
        } finally {
            Files.deleteIfExists(tempCsv);
        }
    }

    /** 2. Tests FileInputStream and FileOutputStream binary copy and metadata persistence. */
    private static void testBinaryBackupStreams() throws Exception {
        Path src = Files.createTempFile("insurex-src-", ".bin");
        Path dst = Files.createTempFile("insurex-dst-", ".bin");
        Path meta = Files.createTempFile("insurex-meta-", ".properties");
        try {
            byte[] payload = new byte[20000];
            for (int i = 0; i < payload.length; i++) {
                payload[i] = (byte) (i * 31 + 7);
            }
            Files.write(src, payload);
            Files.deleteIfExists(meta);

            long copied = BackupService.backupDatabase(src.toFile(), dst.toFile(), meta.toFile());
            assertEquals((long) payload.length, copied, "Binary bytes copied");
            assertTrue(Arrays.equals(payload, Files.readAllBytes(dst)), "Binary copy byte-for-byte identical");
            assertTrue(Files.exists(meta), "Backup properties written via FileOutputStream");
        } finally {
            Files.deleteIfExists(src);
            Files.deleteIfExists(dst);
            Files.deleteIfExists(meta);
        }
    }

    /** 3. Tests Runnable/Thread, synchronized, wait()/notifyAll(), StringBuffer, and interrupt/shutdown. */
    private static void testThreadSynchronizationAndWaitNotify() throws Exception {
        Path tempLog = Files.createTempFile("insurex-audit-", ".log");
        Files.deleteIfExists(tempLog);
        ActivityLogger logger = new ActivityLogger(tempLog.toFile());
        try {
            logger.start();
            int threads = 4;
            int perThread = 10;
            Thread[] producers = new Thread[threads];
            for (int t = 0; t < threads; t++) {
                final int tid = t;
                producers[t] = new Thread(() -> {
                    for (int i = 0; i < perThread; i++) {
                        logger.log("TEST_EVENT", "worker-" + tid + "-msg-" + i);
                    }
                });
                producers[t].start();
            }
            for (Thread p : producers) {
                p.join();
            }
            logger.flushAndWait(5000);
            logger.shutdown();

            assertEquals((long) (threads * perThread), logger.getWrittenCount(),
                    "All concurrent producer events flushed by consumer thread");
            List<String> lines = Files.readAllLines(tempLog);
            assertEquals(threads * perThread, lines.size(), "Audit log file line count matches");
            assertTrue(logger.getSessionHistory().contains("worker-3-msg-9"), "StringBuffer history captured");
        } finally {
            logger.shutdown();
            Files.deleteIfExists(tempLog);
        }
    }

    /** 4. Tests Validator, H2 Database.init(), CRUD DAOs, ON DELETE CASCADE, and 2D summaryMatrix. */
    private static void testValidatorAndH2Crud() throws Exception {
        Path dbFile = Paths.get("data/insurex.mv.db");
        Files.deleteIfExists(dbFile);
        Database.init();

        assertEquals(4.0, Database.scalar("SELECT COUNT(*) FROM customers"), "Seed 4 customers");
        assertEquals(5.0, Database.scalar("SELECT COUNT(*) FROM policies"), "Seed 5 policies");
        assertEquals(3.0, Database.scalar("SELECT COUNT(*) FROM claims"), "Seed 3 claims");

        assertEquals("John", Validator.text("  John  ", "Name"), "Validator.text trims");
        assertThrowsIllegalArg(() -> Validator.text("   ", "Name"), "blank text");
        assertEquals("9876543210", Validator.phone("9876543210"), "Validator.phone valid");
        assertThrowsIllegalArg(() -> Validator.phone("12345"), "short phone");
        assertEquals("a@b.com", Validator.email("a@b.com"), "Validator.email valid");
        assertThrowsIllegalArg(() -> Validator.email("bad-email"), "bad email");
        assertEquals(LocalDate.of(2026, 1, 15), Validator.date("2026-01-15", "Date"), "Validator.date valid");
        assertThrowsIllegalArg(() -> Validator.date("15-01-2026", "Date"), "bad date");
        assertEquals(1234.5, Validator.positive("1,234.5", "Amount"), "Validator.positive strips comma");
        assertThrowsIllegalArg(() -> Validator.positive("-5", "Amount"), "negative number");

        CustomerDao cDao = new CustomerDao();
        PolicyDao pDao = new PolicyDao();
        ClaimDao clDao = new ClaimDao();

        cDao.insert(new Customer(0, "Test User", "9000011111", "test@example.com", "Addr", LocalDate.of(1994, 4, 10)));
        List<Customer> foundC = cDao.findAll("test@example.com");
        assertEquals(1, foundC.size(), "Inserted customer found");
        Customer tc = foundC.get(0);

        cDao.update(new Customer(tc.id(), "Test User Updated", tc.phone(), tc.email(), "New Addr", tc.dob()));
        assertEquals("Test User Updated", cDao.findAll("test@example.com").get(0).name(), "Customer updated");

        pDao.insert(new Policy(0, tc.id(), tc.name(), "Health", 5000, 100000,
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), "Active"));
        Policy tp = pDao.findAll("Test User Updated").get(0);

        clDao.insert(new Claim(0, tp.id(), tp.toString(), LocalDate.of(2026, 5, 1), 25000, "Test Claim", "Pending"));
        assertEquals(1, clDao.findAll("Test Claim").size(), "Inserted claim found");

        Map<String, Integer> counts = pDao.countByType();
        assertEquals(2, counts.get("Health"), "countByType updated");

        Object[][] matrix = pDao.summaryMatrix();
        assertTrue(matrix.length >= 5, "summaryMatrix 2D array populated");
        assertEquals(5, matrix[0].length, "summaryMatrix has 5 columns");

        cDao.delete(tc.id());
        assertTrue(cDao.findAll("Test User Updated").isEmpty(), "Customer deleted");
        assertTrue(pDao.findAll("Test User Updated").isEmpty(), "Policy cascade deleted");
        assertTrue(clDao.findAll("Test Claim").isEmpty(), "Claim cascade deleted");
    }

    /** 5. Tests MainFrame, SwingWorker async refreshes, UI buttons, 2D CSV export matrix, and business rules. */
    private static void testSwingWorkerAndUiIntegration() throws Exception {
        final MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            Ui.applyGlobalFont();
            holder[0] = new MainFrame();
            holder[0].setVisible(true);
        });

        MainFrame frame = holder[0];
        JTabbedPane tabs = findChild(frame.getContentPane(), JTabbedPane.class);
        assertTrue(tabs != null && tabs.getTabCount() == 5, "MainFrame has 5 tabs");

        DashboardPanel dash = (DashboardPanel) tabs.getComponentAt(0);
        CustomerPanel custP = (CustomerPanel) tabs.getComponentAt(1);
        PolicyPanel polP = (PolicyPanel) tabs.getComponentAt(2);
        ClaimPanel claimP = (ClaimPanel) tabs.getComponentAt(3);

        // Wait for initial SwingWorker loads
        dash.awaitWorker();
        custP.awaitWorker();
        polP.awaitWorker();
        claimP.awaitWorker();
        SwingUtilities.invokeAndWait(() -> {});

        // Verify Dashboard cards, BarChart, and 2D summary matrix
        SwingUtilities.invokeAndWait(() -> {
            try {
                dash.setSize(1000, 600);
                dash.doLayout();
                BufferedImage img = new BufferedImage(1000, 600, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = img.createGraphics();
                dash.paint(g2);
                g2.dispose();
                JLabel custCountLbl = getField(dash, DashboardPanel.class, "customers");
                assertEquals("4", custCountLbl.getText(), "Dashboard SwingWorker shows 4 customers");
                assertTrue(dash.getLatestMatrix().length >= 5, "Dashboard 2D matrix loaded");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        // Test CustomerPanel Add button via SwingWorker
        SwingUtilities.invokeAndWait(() -> {
            try {
                tabs.setSelectedIndex(1);
                getField(custP, CustomerPanel.class, "name", JTextField.class).setText("UI Test Customer");
                getField(custP, CustomerPanel.class, "phone", JTextField.class).setText("9911223344");
                getField(custP, CustomerPanel.class, "email", JTextField.class).setText("uitest@example.com");
                getField(custP, CustomerPanel.class, "address", JTextField.class).setText("Chandigarh");
                getField(custP, CustomerPanel.class, "dob", JTextField.class).setText("1993-02-10");
                findButton(custP, "Add").doClick();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        custP.awaitWorker();
        SwingUtilities.invokeAndWait(() -> {});

        JTable cTable = getField(custP, CrudPanel.class, "table");
        assertEquals(5, cTable.getRowCount(), "Customer Add via SwingWorker inserted row");

        // Test PolicyPanel renderer & search selection reset
        SwingUtilities.invokeAndWait(() -> {
            tabs.setSelectedIndex(2);
        });
        polP.awaitWorker();
        SwingUtilities.invokeAndWait(() -> {});

        SwingUtilities.invokeAndWait(() -> {
            try {
                JTable pTable = getField(polP, CrudPanel.class, "table");
                assertEquals(5, pTable.getRowCount(), "Policy table has 5 rows");

                TableCellRenderer idRenderer = pTable.getCellRenderer(1, 0);
                Component idComp = idRenderer.getTableCellRendererComponent(pTable, pTable.getValueAt(1, 0), false, false, 1, 0);
                assertEquals(new Color(0xF7F9FC), idComp.getBackground(), "Striped odd row ID background");

                TableCellRenderer premRenderer = pTable.getCellRenderer(0, 3);
                JLabel premLabel = (JLabel) premRenderer.getTableCellRendererComponent(pTable, pTable.getValueAt(0, 3), false, false, 0, 3);
                assertEquals("12,000.00", premLabel.getText(), "Premium formatted with 2 decimals");

                pTable.setRowSelectionInterval(1, 1);
                assertEquals(1, (Integer) getField(polP, CrudPanel.class, "selectedIndex"), "Row 1 selected");
                JTextField search = getField(polP, CrudPanel.class, "searchField");
                search.setText("Rahul");
                search.postActionEvent();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        polP.awaitWorker();
        SwingUtilities.invokeAndWait(() -> {
            try {
                assertEquals(-1, (Integer) getField(polP, CrudPanel.class, "selectedIndex"), "selectedIndex reset after search");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        // Test ClaimPanel business rule (cannot file claim on Expired policy)
        SwingUtilities.invokeAndWait(() -> {
            try {
                tabs.setSelectedIndex(3);
                JComboBox<Policy> polCombo = getField(claimP, ClaimPanel.class, "policy");
                for (int i = 0; i < polCombo.getItemCount(); i++) {
                    if ("Expired".equals(polCombo.getItemAt(i).status())) {
                        polCombo.setSelectedIndex(i);
                        break;
                    }
                }
                getField(claimP, ClaimPanel.class, "amount", JTextField.class).setText("5000");
                getField(claimP, ClaimPanel.class, "reason", JTextField.class).setText("Check rule");
                Method readForm = ClaimPanel.class.getDeclaredMethod("readForm", int.class, boolean.class);
                readForm.setAccessible(true);
                try {
                    readForm.invoke(claimP, 0, true);
                    throw new AssertionError("Expected error for claim on Expired policy");
                } catch (Exception ex) {
                    assertTrue(ex.getCause() instanceof IllegalArgumentException, "Blocked claim on Expired policy");
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        // Test CSV 2D matrix staging & round-trip import via CustomerPanel
        Path uiCsv = Files.createTempFile("insurex-ui-", ".csv");
        try {
            Method rowsToMatrix = CustomerPanel.class.getDeclaredMethod("rowsToMatrix");
            rowsToMatrix.setAccessible(true);
            String[][] matrix = (String[][]) rowsToMatrix.invoke(custP);
            assertEquals(5, matrix.length, "CustomerPanel rowsToMatrix 2D array row count");
            CsvService.exportCsv(uiCsv.toFile(), new String[]{"ID", "Name", "Phone", "Email", "Address", "DOB"}, matrix);
            List<String[]> parsed = CsvService.readCsv(uiCsv.toFile());
            assertEquals(5, parsed.size(), "Customer CSV round-trip parsed count");
        } finally {
            Files.deleteIfExists(uiCsv);
        }

        SwingUtilities.invokeAndWait(frame::dispose);
        File testLog = new File("data/insurex-audit.log");
        if (testLog.exists()) {
            // Keep workspace clean after test run
            ActivityLogger.getInstance().shutdown();
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T getField(Object obj, Class<?> cls, String name) throws Exception {
        Field f = cls.getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(obj);
    }

    private static <T> T getField(Object obj, Class<?> cls, String name, Class<T> type) throws Exception {
        return type.cast(getField(obj, cls, name));
    }

    private static JButton findButton(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) {
                return b;
            }
            if (c instanceof Container sub) {
                JButton found = findButton(sub, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static <T extends Component> T findChild(Container root, Class<T> type) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c)) {
                return type.cast(c);
            }
            if (c instanceof Container sub) {
                T found = findChild(sub, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
