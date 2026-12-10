package com.securelife.claims;

import com.securelife.claims.analytics.ClaimAnalytics;
import com.securelife.claims.decision.ClaimDecision;
import com.securelife.claims.model.*;
import com.securelife.claims.modern.ModernFeatures;
import com.securelife.claims.processing.*;
import com.securelife.claims.reactive.ReactiveClaimService;
import com.securelife.claims.store.ClaimStore;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import reactor.core.publisher.Flux;

import static com.securelife.claims.model.ClaimStatus.*;
import static com.securelife.claims.model.ClaimType.*;

public class ClaimApplication {

    public static void main(String[] args) throws Throwable {
        BigDecimal threshold = new BigDecimal(args.length > 0 ? args[0] : "50000");
        var store = new ClaimStore<Claim>(Claim::claimId);

        heading("Submission");
        List<Claim> samples = List.of(
                claim(2001, 1001, "Aarav Sharma", MOTOR, "45000", SUBMITTED),
                claim(2002, 1002, "Mira Nair", HEALTH, "82000", SUBMITTED),
                claim(2003, 1003, "Kabir Das", MOTOR, "18000", UNDER_REVIEW),
                claim(2004, 1004, "Sana Khan", HEALTH, "125000", SUBMITTED),
                claim(2005, 1005, "Rohan Iyer", MOTOR, "64000", REJECTED),
                claim(2006, 1002, "Mira Nair", HEALTH, "22000", SUBMITTED));
        samples.forEach(c -> ClaimProcessor.submit(store, c));
        try {
            ClaimProcessor.submit(store, claim(2007, 1007, "Test", MOTOR, "-5", SUBMITTED));
        } catch (IllegalArgumentException e) {
            System.out.println("  rejected input: " + e.getMessage());
        }
        ClaimStore.printAndReturn(store.findAll());

        heading("start() vs run()");
        ThreadDemos.startVersusRun();
        heading("Thread lifecycle");
        ThreadDemos.lifecycle();

        heading("Concurrent processing");
        List<Claim> pending = ClaimAnalytics.filter(store.findAll(), c -> c.status() == SUBMITTED);
        List<Thread> workers = new ArrayList<>();
        for (int i = 0; i < pending.size(); i++) {
            Claim c = pending.get(i);
            workers.add(i == 0 ? new ClaimProcessor.ClaimThread(c)
                    : new Thread(new ClaimProcessor.ClaimTask(c), "runnable-" + c.claimId()));
        }
        workers.forEach(Thread::start);
        for (Thread t : workers) t.join();

        List<Claim> all = store.findAll();
        heading("Summary");
        System.out.println("  counts: " + ClaimAnalytics.countByStatus(all));
        System.out.println("  total claimed: INR " + ClaimAnalytics.total(all));
        System.out.println("  distinct policies: " + ClaimAnalytics.distinctPolicies(all));
        view("Above INR " + threshold, ClaimAnalytics.above(all, threshold));
        view("MOTOR", ClaimAnalytics.filter(all, c -> c.claimType() == MOTOR));
        view("UNDER_REVIEW", ClaimAnalytics.filter(all, c -> c.status() == UNDER_REVIEW));
        view("By amount, highest first", ClaimAnalytics.byAmountDescending(all));

        heading("Generics");
        var notes = new ClaimStore<String>(s -> s);
        notes.add("policy verified");
        notes.add("documents received");
        ClaimStore.display(notes.findAll());
        ClaimStore.printAndReturn(List.of(1, 2, 3));
        System.out.println("  sum: " + ClaimStore.sum(all.stream().map(Claim::claimAmount).toList()));
        List<Object> sink = new ArrayList<>();
        ClaimStore.<Claim>copyInto(all, sink); // target is List<? super Claim>
        System.out.println("  copied into List<Object>: " + sink.size());

        heading("Reactive");
        var service = new ReactiveClaimService(store);
        Flux<String> feed = service.highValueFeed(Flux.fromIterable(all), new BigDecimal("25000"));
        System.out.println("  pipeline defined, nothing has run yet");
        feed.subscribe(m -> System.out.println("  received: " + m));
        service.findById("CLM-2004").subscribe(c -> System.out.println("  Mono: " + c));
        service.findById("CLM-9999")
                .map(Claim::toString)
                .onErrorReturn("fallback: claim not found")
                .subscribe(m -> System.out.println("  " + m));
        service.processingResults(Flux.just("CLM-2001", "CLM-9999", "CLM-2002"))
                .doOnNext(m -> System.out.println("  " + m))
                .blockLast(); // block only at the edge of this console app

        heading("Decisions (sealed + pattern switch)");
        all.stream().map(ClaimDecision::evaluate).map(ClaimDecision::describe)
                .forEach(s -> System.out.println("  " + s));

        heading("Record pattern");
        ModernFeatures.recordPattern(all.getFirst());
        heading("Virtual threads");
        // fresh copies, so earlier results are left untouched
        ModernFeatures.virtualThreads(List.of(
                claim(3001, 1001, "Demo A", MOTOR, "100", SUBMITTED),
                claim(3002, 1002, "Demo B", HEALTH, "200", SUBMITTED),
                claim(3003, 1003, "Demo C", MOTOR, "300", SUBMITTED)));
        heading("Scoped value");
        ModernFeatures.scopedValue();
        heading("Foreign function");
        ModernFeatures.nativeCall("CLM-2001");
        heading("Hidden class");
        ModernFeatures.hiddenClass();
    }

    private static Claim claim(int id, int policy, String name, ClaimType type,
                               String amount, ClaimStatus status) {
        return new Claim("CLM-" + id, "POL-" + policy, name, type,
                new BigDecimal(amount), Instant.now(), status);
    }

    private static void heading(String title) { System.out.println("\n== " + title + " =="); }

    private static void view(String title, List<Claim> claims) {
        System.out.println(" " + title);
        claims.forEach(c -> System.out.println("  " + c));
    }
}
