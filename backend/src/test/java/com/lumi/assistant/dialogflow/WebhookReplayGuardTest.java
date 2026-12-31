package com.lumi.assistant.dialogflow;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for WebhookReplayGuard — no Spring context. */
class WebhookReplayGuardTest {

    @Test
    void duplicateResponseIdIsRejected() {
        WebhookReplayGuard guard = new WebhookReplayGuard(300, 100);
        assertTrue(guard.tryAccept("resp-1"));
        assertFalse(guard.tryAccept("resp-1"));
        assertTrue(guard.tryAccept("resp-2"));
    }

    @Test
    void blankResponseIdIsAllowed() {
        WebhookReplayGuard guard = new WebhookReplayGuard(300, 100);
        assertTrue(guard.tryAccept(null));
        assertTrue(guard.tryAccept(""));
    }

    @Test
    void expiredEntriesArePurged() throws Exception {
        WebhookReplayGuard guard = new WebhookReplayGuard(1, 100);
        assertTrue(guard.tryAccept("resp-old"));
        Thread.sleep(2200);
        // After TTL the same id is accepted again and the old entry is purged.
        assertTrue(guard.tryAccept("resp-old"));
        assertEquals(1, guard.size());
    }

    @Test
    void sizeIsBoundedByMaxEntries() {
        WebhookReplayGuard guard = new WebhookReplayGuard(300, 3);
        for (int i = 0; i < 10; i++) {
            assertTrue(guard.tryAccept("resp-" + i));
        }
        assertTrue(guard.size() <= 3, "size was " + guard.size());
    }

    @Test
    void concurrentThreadsAcceptAnIdOnlyOnce() throws Exception {
        WebhookReplayGuard guard = new WebhookReplayGuard(300, 1000);
        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                if (guard.tryAccept("same-id")) {
                    accepted.incrementAndGet();
                }
            });
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS));
        assertEquals(1, accepted.get());
    }
}
