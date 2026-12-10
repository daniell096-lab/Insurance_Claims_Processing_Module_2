package com.securelife.claims.modern;

import com.securelife.claims.model.Claim;
import com.securelife.claims.processing.ClaimProcessor;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.util.List;
import java.util.concurrent.Executors;

public class ModernFeatures {
    private static final ScopedValue<String> CORRELATION_ID = ScopedValue.newInstance();

    record ClaimSummary(String claimId, String customer) {}

    public static void virtualThreads(List<Claim> claims) throws InterruptedException {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            claims.forEach(c -> executor.submit(new ClaimProcessor.ClaimTask(c)));
        } // close() waits for all tasks
        Thread.startVirtualThread(() -> System.out.println("  one-off virtual thread done")).join();
    }

    public static void scopedValue() {
        ScopedValue.where(CORRELATION_ID, "REQ-42").run(() -> audit("CLM-2001"));
        System.out.println("  bound outside scope? " + CORRELATION_ID.isBound());
    }

    private static void audit(String claimId) {
        System.out.println("  [" + CORRELATION_ID.get() + "] audit " + claimId);
    }

    public static void recordPattern(Claim c) {
        Object o = new ClaimSummary(c.claimId(), c.customerName());
        if (o instanceof ClaimSummary(String id, String name))
            System.out.println("  summary: " + id + " / " + name);
    }

    /** Calls C strlen through the Foreign Function & Memory API. */
    public static void nativeCall(String text) throws Throwable {
        Linker linker = Linker.nativeLinker();
        MethodHandle strlen = linker.downcallHandle(
                linker.defaultLookup().find("strlen").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS)); // 64-bit size_t
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment cString = arena.allocateFrom(text);
            System.out.println("  strlen(" + text + ") = " + (long) strlen.invokeExact(cString));
        } // off-heap memory freed here
    }

    /** The JVM implements lambdas with hidden classes. */
    public static void hiddenClass() {
        Runnable r = () -> {};
        System.out.println("  lambda class is hidden: " + r.getClass().isHidden());
    }
}
