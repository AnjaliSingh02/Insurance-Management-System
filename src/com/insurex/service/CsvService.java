package com.insurex.service;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

/**
 * CSV import/export helper using FileWriter/BufferedWriter, FileReader/BufferedReader,
 * StreamTokenizer, StringBuilder, and 2D String[][] matrices.
 */
public final class CsvService {

    private CsvService() {
    }

    /**
     * Exports a 2D String[][] matrix to a CSV file using StringBuilder and BufferedWriter(FileWriter).
     */
    public static int exportCsv(File file, String[] headers, String[][] matrix) throws IOException {
        StringBuilder sb = new StringBuilder();
        appendCsvRow(sb, headers);
        for (String[] row : matrix) {
            appendCsvRow(sb, row);
        }

        File parent = file.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(sb.toString());
        }
        return matrix.length;
    }

    /** Appends one escaped CSV row into a StringBuilder. */
    public static void appendCsvRow(StringBuilder sb, String[] cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String cell = cells[i] == null ? "" : cells[i];
            if (cell.indexOf(',') >= 0 || cell.indexOf('"') >= 0) {
                sb.append('"').append(cell.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(cell);
            }
        }
        sb.append(System.lineSeparator());
    }

    /**
     * Reads a CSV file using BufferedReader(FileReader) and parses each data row
     * using StreamTokenizer (skipping the header row).
     */
    public static List<String[]> readCsv(File file) throws IOException {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            boolean headerSkipped = false;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (!headerSkipped) {
                    headerSkipped = true;
                    continue;
                }
                rows.add(parseCsvLine(line));
            }
        }
        return rows;
    }

    /**
     * Tokenizes a single CSV line using java.io.StreamTokenizer, preserving dates,
     * email addresses, phone numbers, empty cells, and quoted strings containing commas.
     */
    public static String[] parseCsvLine(String line) throws IOException {
        List<String> fields = new ArrayList<>();
        java.io.StreamTokenizer tokenizer = new java.io.StreamTokenizer(new StringReader(line));
        tokenizer.resetSyntax();
        tokenizer.wordChars(32, 126);
        tokenizer.wordChars(128, 255);
        tokenizer.ordinaryChar(',');
        tokenizer.quoteChar('"');
        tokenizer.eolIsSignificant(false);

        boolean expectingField = true;
        int token;
        while ((token = tokenizer.nextToken()) != java.io.StreamTokenizer.TT_EOF) {
            if (token == ',') {
                if (expectingField) {
                    fields.add("");
                }
                expectingField = true;
            } else if (token == java.io.StreamTokenizer.TT_WORD || token == '"') {
                String value = tokenizer.sval == null ? "" : tokenizer.sval;
                // Handle CSV-style doubled quotes if consecutive quoted tokens appear
                if (!expectingField && !fields.isEmpty() && token == '"') {
                    int lastIdx = fields.size() - 1;
                    fields.set(lastIdx, fields.get(lastIdx) + '"' + value);
                } else {
                    fields.add(value.trim());
                }
                expectingField = false;
            }
        }
        if (expectingField) {
            fields.add("");
        }
        return fields.toArray(new String[0]);
    }
}
