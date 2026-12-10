package com.securelife.claims.processing;

import com.securelife.claims.model.*;
import com.securelife.claims.store.ClaimStore;

public class ClaimProcessor {

    public static void submit(ClaimStore<Claim> store, Claim c) {
        if (c == null) throw new IllegalArgumentException("Claim is required");
        if (isBlank(c.claimId()) || isBlank(c.policyNumber()) || isBlank(c.customerName())
                || c.claimType() == null || c.submissionTime() == null || c.status() == null)
            throw new IllegalArgumentException("Missing mandatory field in " + c.claimId());
        if (c.claimAmount() == null || c.claimAmount().signum() <= 0)
            throw new IllegalArgumentException("Amount must be positive: " + c.claimId());
        if (!store.add(c))
            throw new IllegalArgumentException("Duplicate claim ID: " + c.claimId());
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }

    public static void process(Claim c) {
        try {
            Thread.sleep(300); // pauses this thread only; releases no locks
            c.setStatus(ClaimStatus.UNDER_REVIEW);
            System.out.println("  " + c.claimId() + " -> UNDER_REVIEW on " + Thread.currentThread());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // preserve the interrupt; claim stays SUBMITTED
        }
    }

    /** Style 1: the task IS a thread, and uses up its only superclass slot. */
    public static class ClaimThread extends Thread {
        private final Claim claim;
        public ClaimThread(Claim claim) {
            super("thread-" + claim.claimId());
            this.claim = claim;
        }
        @Override public void run() { process(claim); }
    }

    /** Style 2: the task is separate from whatever runs it (thread, pool, virtual thread). */
    public static class ClaimTask implements Runnable {
        private final Claim claim;
        public ClaimTask(Claim claim) { this.claim = claim; }
        @Override public void run() { process(claim); }
    }
}
