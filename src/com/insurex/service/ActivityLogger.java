package com.insurex.service;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedList;
import java.util.Queue;

/**
 * Thread-safe background audit logger demonstrating an explicit producer-consumer
 * pattern using Thread, Runnable, synchronized, wait()/notifyAll(), sleep(),
 * interrupt() handling, StringBuffer, and BufferedWriter/FileWriter.
 */
public final class ActivityLogger implements Runnable {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ActivityLogger INSTANCE = new ActivityLogger();

    private final Queue<String> queue = new LinkedList<>();
    private final StringBuffer historyBuffer = new StringBuffer();
    private final File logFile;

    private Thread workerThread;
    private boolean running = false;
    private long writtenCount = 0;

    private ActivityLogger() {
        this(new File("data/insurex-audit.log"));
    }

    /** Visible for testing with an isolated log file. */
    public ActivityLogger(File logFile) {
        this.logFile = logFile;
    }

    public static ActivityLogger getInstance() {
        return INSTANCE;
    }

    /** Starts the consumer worker thread if not already running. */
    public synchronized void start() {
        if (running) {
            return;
        }
        File parent = logFile.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        running = true;
        workerThread = new Thread(this, "InsureX-AuditLogger");
        workerThread.setDaemon(true);
        workerThread.start();
    }

    /** Producer method: formats an event with StringBuffer and wakes the consumer thread. */
    public synchronized void log(String action, String details) {
        if (!running) {
            start();
        }
        StringBuffer entry = new StringBuffer();
        entry.append('[').append(LocalDateTime.now().format(TS)).append("] ");
        entry.append(action).append(" - ").append(details);
        String line = entry.toString();

        queue.offer(line);
        historyBuffer.append(line).append(System.lineSeparator());
        notifyAll();
    }

    /** Consumer loop: waits for queued log entries and flushes them to disk. */
    @Override
    public void run() {
        while (true) {
            String nextEntry;
            synchronized (this) {
                while (queue.isEmpty() && running) {
                    try {
                        wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        if (!running) {
                            break;
                        }
                    }
                }
                if (queue.isEmpty() && !running) {
                    break;
                }
                nextEntry = queue.poll();
            }

            if (nextEntry != null) {
                writeEntry(nextEntry);
                try {
                    // Yield briefly between disk writes so burst events batch cleanly
                    Thread.sleep(5);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private void writeEntry(String line) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(logFile, true))) {
            writer.write(line);
            writer.newLine();
            synchronized (this) {
                writtenCount++;
                notifyAll();
            }
        } catch (IOException ex) {
            System.err.println("Audit log write failed: " + ex.getMessage());
        }
    }

    /** Returns an in-memory snapshot of session log lines built with StringBuffer. */
    public synchronized String getSessionHistory() {
        return historyBuffer.toString();
    }

    /** Returns how many log entries have been flushed to disk. */
    public synchronized long getWrittenCount() {
        return writtenCount;
    }

    /** Waits until all currently queued messages are flushed (used by tests and shutdown). */
    public synchronized void flushAndWait(long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!queue.isEmpty()) {
            long remaining = deadline - System.currentTimeMillis();
            if (remaining <= 0) {
                break;
            }
            wait(remaining);
        }
    }

    /** Gracefully stops the logger thread, flushing pending entries and handling interrupt(). */
    public void shutdown() {
        Thread threadToJoin;
        synchronized (this) {
            if (!running) {
                return;
            }
            running = false;
            notifyAll();
            threadToJoin = workerThread;
        }
        if (threadToJoin != null) {
            try {
                threadToJoin.join(1500);
                if (threadToJoin.isAlive()) {
                    threadToJoin.interrupt();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                threadToJoin.interrupt();
            }
        }
    }
}
