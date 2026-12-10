package com.securelife.claims.store;

import java.util.*;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.function.Function;

/** Thread-safe generic repository, ordered by key. */
public class ClaimStore<T> {
    private final Map<String, T> items = new ConcurrentSkipListMap<>();
    private final Function<? super T, String> keyOf;

    public ClaimStore(Function<? super T, String> keyOf) { this.keyOf = keyOf; }

    /** Returns false if the key already exists. */
    public boolean add(T item) { return items.putIfAbsent(keyOf.apply(item), item) == null; }

    public Optional<T> find(String key) { return Optional.ofNullable(items.get(key)); }

    public List<T> findAll() { return List.copyOf(items.values()); }

    /** Generic method. */
    public static <E> List<E> printAndReturn(List<E> list) {
        list.forEach(item -> System.out.println("  " + item));
        return list;
    }

    /** Unbounded wildcard: read-only, element type irrelevant. */
    public static void display(List<?> list) {
        for (Object o : list) System.out.println("  - " + o);
    }

    /** Upper bound: we READ Numbers from the list (producer extends). */
    public static double sum(List<? extends Number> numbers) {
        return numbers.stream().mapToDouble(Number::doubleValue).sum();
    }

    /** Lower bound: we WRITE elements into the target (consumer super). */
    public static <E> void copyInto(List<? extends E> source, List<? super E> target) {
        target.addAll(source);
    }
}
