package com.insurex.model;

import java.time.LocalDate;

/** An insurance policy that belongs to one customer. */
public record Policy(int id, int customerId, String customerName, String type,
                     double premium, double coverage,
                     LocalDate startDate, LocalDate endDate, String status) {

    /** Shown in combo boxes. */
    @Override
    public String toString() {
        return "POL-" + id + " | " + customerName + " | " + type;
    }
}
