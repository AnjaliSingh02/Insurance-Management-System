package com.insurex.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

/**
 * Binary file backup and configuration service using FileInputStream and FileOutputStream.
 */
public final class BackupService {

    private static final int BUFFER_SIZE = 8192;
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private BackupService() {
    }

    /**
     * Copies a binary file (such as data/insurex.mv.db) byte-for-byte using
     * FileInputStream and FileOutputStream, returning total bytes copied.
     */
    public static long copyBinary(File source, File destination) throws IOException {
        if (!source.exists()) {
            throw new IOException("Source file not found: " + source.getPath());
        }
        File parent = destination.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        long totalBytes = 0;
        byte[] buffer = new byte[BUFFER_SIZE];
        try (FileInputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(destination)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                totalBytes += read;
            }
        }
        return totalBytes;
    }

    /**
     * Backs up the H2 database file and records backup metadata in a properties file
     * using FileOutputStream / FileInputStream.
     */
    public static long backupDatabase(File dbFile, File backupFile, File metaFile) throws IOException {
        long bytes = copyBinary(dbFile, backupFile);
        Properties props = new Properties();
        if (metaFile.exists()) {
            try (FileInputStream in = new FileInputStream(metaFile)) {
                props.load(in);
            }
        }
        int count = Integer.parseInt(props.getProperty("backup.count", "0")) + 1;
        props.setProperty("backup.count", String.valueOf(count));
        props.setProperty("backup.lastTimestamp", LocalDateTime.now().format(TS));
        props.setProperty("backup.lastBytes", String.valueOf(bytes));
        props.setProperty("backup.lastFile", backupFile.getPath());
        try (FileOutputStream out = new FileOutputStream(metaFile)) {
            props.store(out, "InsureX Binary Backup Metadata");
        }
        return bytes;
    }
}
