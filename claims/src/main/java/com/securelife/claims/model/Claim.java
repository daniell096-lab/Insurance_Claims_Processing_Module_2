package com.securelife.claims.model;

import java.math.BigDecimal;
import java.time.Instant;

/** A class, not a record, because status changes. */
public class Claim {
    private final String claimId, policyNumber, customerName;
    private final ClaimType claimType;
    private final BigDecimal claimAmount;
    private final Instant submissionTime;
    private volatile ClaimStatus status; // volatile: workers write, other threads read

    public Claim(String claimId, String policyNumber, String customerName, ClaimType claimType,
                 BigDecimal claimAmount, Instant submissionTime, ClaimStatus status) {
        this.claimId = claimId;
        this.policyNumber = policyNumber;
        this.customerName = customerName;
        this.claimType = claimType;
        this.claimAmount = claimAmount;
        this.submissionTime = submissionTime;
        this.status = status;
    }

    public String claimId() { return claimId; }
    public String policyNumber() { return policyNumber; }
    public String customerName() { return customerName; }
    public ClaimType claimType() { return claimType; }
    public BigDecimal claimAmount() { return claimAmount; }
    public Instant submissionTime() { return submissionTime; }
    public ClaimStatus status() { return status; }
    public void setStatus(ClaimStatus status) { this.status = status; }

    @Override public String toString() {
        return "%s %s %-12s %-6s INR %s %s".formatted(
                claimId, policyNumber, customerName, claimType, claimAmount, status);
    }
}
