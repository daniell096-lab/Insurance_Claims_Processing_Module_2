package com.securelife.claims.analytics;

import com.securelife.claims.model.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class ClaimAnalytics {

    public static List<Claim> filter(List<Claim> claims, Predicate<Claim> rule) {
        return claims.stream().filter(rule).collect(Collectors.toList());
    }

    public static List<Claim> above(List<Claim> claims, BigDecimal threshold) {
        return filter(claims, c -> c.claimAmount().compareTo(threshold) > 0); // one-parameter lambda
    }

    public static List<Claim> byAmountDescending(List<Claim> claims) {
        return claims.stream()
                .sorted((a, b) -> b.claimAmount().compareTo(a.claimAmount())) // two parameters
                .toList();
    }

    public static List<String> distinctPolicies(List<Claim> claims) {
        return claims.stream().map(Claim::policyNumber).distinct().sorted().toList();
    }

    public static BigDecimal total(List<Claim> claims) {
        return claims.stream().map(Claim::claimAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static Map<ClaimStatus, Long> countByStatus(List<Claim> claims) {
        Map<ClaimStatus, Long> counts = claims.stream().collect(Collectors.groupingBy(
                Claim::status, () -> new EnumMap<>(ClaimStatus.class), Collectors.counting()));
        for (ClaimStatus s : ClaimStatus.values()) counts.putIfAbsent(s, 0L);
        return counts;
    }
}
