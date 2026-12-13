package com.insurex.model;

import java.time.LocalDate;

/** A customer who buys insurance policies. */
public record Customer(int id, String name, String phone, String email, String address, LocalDate dob) {

    /** Shown in combo boxes. */
    @Override
    public String toString() {
        return id + " - " + name;
    }
}
