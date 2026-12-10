package com.securelife.claims.processing;

public class ThreadDemos {

    public static void startVersusRun() throws InterruptedException {
        Runnable who = () -> System.out.println("  executing on " + Thread.currentThread().getName());
        Thread t = new Thread(who, "claim-worker");
        t.run();   // ordinary method call on the caller's thread
        t.start(); // new thread runs run()
        t.join();
    }

    public static void lifecycle() throws InterruptedException {
        final Object lock = new Object();
        final boolean[] released = {false};

        Thread t = new Thread(() -> {
            System.out.println("  " + Thread.currentThread().getState() + " (inside run)");
            synchronized (lock) {                 // BLOCKED while main holds the lock
                while (!released[0]) {
                    try { lock.wait(); }          // WAITING, and releases the lock
                    catch (InterruptedException e) { return; }
                }
            }
            try { Thread.sleep(500); }            // TIMED_WAITING
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });

        System.out.println("  " + t.getState() + " (before start)");
        synchronized (lock) {
            t.start();
            Thread.sleep(100);                    // sleeping does NOT release the lock
            report(t, Thread.State.BLOCKED);
        }
        report(t, Thread.State.WAITING);
        synchronized (lock) {
            released[0] = true;
            lock.notifyAll();
        }
        report(t, Thread.State.TIMED_WAITING);
        t.join();
        System.out.println("  " + t.getState() + " (after join)");
    }

    /** Polls with a deadline rather than assuming exact timing. */
    private static void report(Thread t, Thread.State wanted) throws InterruptedException {
        long deadline = System.nanoTime() + 2_000_000_000L;
        while (t.getState() != wanted && System.nanoTime() < deadline) Thread.sleep(5);
        System.out.println("  " + t.getState());
    }
}
