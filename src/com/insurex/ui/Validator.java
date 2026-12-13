package com.insurex.ui;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Input validation. Every method either returns the cleaned value or throws an
 * IllegalArgumentException whose message is shown to the user.
 */
public final class Validator {

    private Validator() {
    }

    public static String text(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value.trim();
    }

    public static String phone(String value) {
        String v = text(value, "Phone");
        if (!v.matches("\\d{10}")) {
            throw new IllegalArgumentException("Phone must be exactly 10 digits.");
        }
        return v;
    }

    public static String email(String value) {
        String v = text(value, "Email");
        if (!v.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            throw new IllegalArgumentException("Enter a valid email, e.g. name@example.com");
        }
        return v;
    }

    public static LocalDate date(String value, String field) {
        String v = text(value, field);
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(field + " must be in yyyy-MM-dd format, e.g. 2026-11-25.");
        }
    }

    public static double positive(String value, String field) {
        String v = text(value, field).replace(",", "");
        try {
            double d = Double.parseDouble(v);
            if (d <= 0) {
                throw new IllegalArgumentException(field + " must be greater than 0.");
            }
            return d;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a number.");
        }
    }
}
