package com.courseregistration.testsupport;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Runs workers (and an optional reader) so they all start together on one {@link CountDownLatch}.
 * Failures in worker or reader threads would not fail a JUnit test by themselves, so they are
 * collected in a thread-safe list. Latch timeouts make a deadlock fail the test instead of hanging.
 */
public final class Race {
    private static final long TIMEOUT_SECONDS = 30;

    private Race() {
    }

    /**
     * @param workers   run once each, all released together
     * @param readerStep run repeatedly by one extra thread until all workers finish, plus once more
     *                  afterwards; may be null
     * @return the problems found (exceptions, timeouts); empty means none
     */
    public static List<String> run(List<Runnable> workers, Runnable readerStep) throws InterruptedException {
        List<String> errors = new CopyOnWriteArrayList<>();
        boolean hasReader = readerStep != null;
        ExecutorService pool = Executors.newFixedThreadPool(workers.size() + (hasReader ? 1 : 0));
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch workersDone = new CountDownLatch(workers.size());
        CountDownLatch readerDone = new CountDownLatch(hasReader ? 1 : 0);
        java.util.concurrent.atomic.AtomicBoolean stopFlag = new java.util.concurrent.atomic.AtomicBoolean(false);

        for (Runnable worker : workers) {
            pool.execute(() -> {
                try {
                    start.await();
                    worker.run();
                } catch (Throwable t) {
                    errors.add("worker failed: " + t);
                } finally {
                    workersDone.countDown();
                }
            });
        }
        if (hasReader) {
            pool.execute(() -> {
                try {
                    start.await();
                    while (!stopFlag.get()) {
                        readerStep.run();
                        Thread.yield();
                    }
                    readerStep.run();
                } catch (Throwable t) {
                    errors.add("reader failed: " + t);
                } finally {
                    readerDone.countDown();
                }
            });
        }

        start.countDown();
        if (!workersDone.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            errors.add("timeout: workers did not finish (possible deadlock)");
        }
        stopFlag.set(true);
        if (!readerDone.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            errors.add("timeout: reader did not finish");
        }
        pool.shutdownNow();
        return errors;
    }
}
