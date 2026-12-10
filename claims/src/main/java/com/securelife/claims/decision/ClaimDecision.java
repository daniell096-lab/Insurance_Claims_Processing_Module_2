package com.securelife.claims.decision;

import com.securelife.claims.model.*;
import java.math.BigDecimal;

public sealed interface ClaimDecision {
    record Approved(String claimId, BigDecimal amount) implements ClaimDecision {}
    record Rejected(String claimId, String reason) implements ClaimDecision {}
    record NeedsReview(String claimId, String reason) implements ClaimDecision {}

    /** Illustrative rules only. This recommends; it does not change claim status. */
    static ClaimDecision evaluate(Claim c) {
        if (c.status() == ClaimStatus.REJECTED)
            return new Rejected(c.claimId(), "previously rejected");
        if (c.claimAmount().compareTo(new BigDecimal("75000")) > 0)
            return new NeedsReview(c.claimId(), "high value");
        return new Approved(c.claimId(), c.claimAmount());
    }

    /** Exhaustive switch with record patterns: no default needed. */
    static String describe(ClaimDecision d) {
        return switch (d) {
            case Approved(var id, var amount) -> id + " approved for INR " + amount;
            case Rejected(var id, var why) -> id + " rejected: " + why;
            case NeedsReview(var id, var why) -> id + " needs review: " + why;
        };
    }
}
