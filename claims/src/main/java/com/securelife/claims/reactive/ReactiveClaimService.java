package com.securelife.claims.reactive;

import com.securelife.claims.model.Claim;
import com.securelife.claims.store.ClaimStore;
import java.math.BigDecimal;
import java.time.Duration;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

public class ReactiveClaimService {
    private final ClaimStore<Claim> store;

    public ReactiveClaimService(ClaimStore<Claim> store) { this.store = store; }

    public Flux<String> highValueFeed(Flux<Claim> claims, BigDecimal minimum) {
        return claims
                .filter(c -> c.claimAmount() != null && c.claimAmount().signum() > 0)
                .filter(c -> c.claimAmount().compareTo(minimum) >= 0)
                .map(c -> "Processing " + c.claimId() + " (INR " + c.claimAmount() + ")")
                .doOnNext(m -> System.out.println("  doOnNext: " + m));
    }

    public Mono<Claim> findById(String id) {
        return Mono.defer(() -> Mono.justOrEmpty(store.find(id)))
                .switchIfEmpty(Mono.error(new IllegalArgumentException("No claim " + id)));
    }

    /** Up to 3 lookups at once; results arrive in completion order. */
    public Flux<String> processingResults(Flux<String> ids) {
        return ids.flatMap(id -> findById(id)
                .delayElement(Duration.ofMillis(100), Schedulers.parallel())
                .map(c -> c.claimId() + " processed")
                .onErrorResume(e -> Mono.just("Recovered: " + e.getMessage())), 3);
    }
}
