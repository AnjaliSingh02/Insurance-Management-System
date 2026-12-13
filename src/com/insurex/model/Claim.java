package com.insurex.model;

import java.time.LocalDate;

/** A claim made against a policy. */
public record Claim(int id, int policyId, String policyLabel, LocalDate claimDate,
                    double amount, String reason, String status) {
}
