# Design note

## Structure
`model` holds the data, `store` the generic repository, `processing` validation and threads, `analytics` the stream queries, `reactive` the Reactor flows, `decision` the sealed hierarchy, `modern` the smaller feature demos. `ClaimApplication` runs everything in order.

`Claim` is a regular class because its status changes. Money uses `BigDecimal` to avoid rounding errors.

## Concurrency
`ClaimThread` extends `Thread`; `ClaimTask` implements `Runnable`. `Runnable` is more flexible: it leaves the superclass free, separates the work from the execution mechanism, and can be given to a thread, an executor or a virtual thread.

`start()` creates a new thread that calls `run()`. Calling `run()` directly executes on the caller's thread.

| State | Meaning | Where shown |
|---|---|---|
| NEW | created, not started | before `start()` |
| RUNNABLE | running or ready to run | inside `run()` |
| BLOCKED | waiting to enter `synchronized` | main holds the lock |
| WAITING | waiting with no time limit | `lock.wait()` |
| TIMED_WAITING | waiting with a time limit | `Thread.sleep()` |
| TERMINATED | finished | after `join()` |

`sleep()` pauses the current thread and keeps its locks; `wait()` releases the monitor it is called on. The lifecycle demo shows both.

Shared data is kept simple: a concurrent sorted map in the store, a `volatile` status, one thread per claim, and `join()` before summaries. `volatile` gives visibility, not atomic check-then-act. If two workers could take the same claim, an atomic transition would be needed.

## Reactive programming
A blocking, sequential loop makes each claim wait for all earlier ones. In a burst, latency grows with the queue, and a thread sits idle during every I/O wait. One failure can also stop the loop.

A `Flux` (0..N items) or `Mono` (0..1) only *describes* work; it runs on `subscribe()` (or `block()`, which subscribes). `flatMap` limits concurrency to 3, and `onErrorResume` / `onErrorReturn` replace a failure with a fallback.

Reactive code suits I/O-heavy services and streaming updates. It is not automatically faster, is harder to debug, and is unnecessary for small or CPU-bound workloads.

## Lambdas and streams
Lambdas express filtering rules (one parameter) and sort order (two). A stream does not store data; it processes a source. `filter`, `map` and `sorted` are lazy and run only when a terminal operation such as `collect`, `toList` or `reduce` is called.

## Generics
`ClaimStore<T>` works with `Claim` and `String`. The compiler rejects wrong types and no casts are needed. `? extends Number` is for reading, `? super E` for writing, and `?` when the element type does not matter.

## Modern Java
- **Sealed types, pattern switch, record patterns:** the compiler knows every decision type, so adding one breaks the switch until it is handled.
- **Virtual threads:** cheap JVM-scheduled threads for many blocking tasks. They do not speed up CPU work. They reuse the same `Runnable` as the platform-thread example.
- **Scoped values:** read-only context bound for a limited scope, with no manual cleanup unlike `ThreadLocal`. Ordinary executor tasks do not inherit the binding.
- **Foreign Function & Memory API:** calls C `strlen` using memory that an `Arena` frees, without JNI code.
- **Hidden classes:** classes generated at runtime that other code cannot find by name, used by frameworks and by lambdas. A framework would define one like this (`classBytes` come from a bytecode generator):

```java
var hidden = MethodHandles.lookup().defineHiddenClass(classBytes, true);
Class<?> impl = hidden.lookupClass();
```
