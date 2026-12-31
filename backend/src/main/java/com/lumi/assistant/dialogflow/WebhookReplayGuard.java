package com.lumi.assistant.dialogflow;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bounded, thread-safe in-memory replay guard for Dialogflow webhook requests.
 *
 * <p>Keyed on the Dialogflow {@code responseId}. An id seen within the TTL is
 * rejected as a replay. The map is capped at {@code maxEntries}; expired
 * entries are purged on every insert and, when the cap is reached, the oldest
 * entries are evicted so memory stays bounded.</p>
 *
 * <p>This is instance-local: with several backend instances a replay could
 * still reach a different instance. It is a defence-in-depth measure, not a
 * distributed replay cache.</p>
 */
@Component
public class WebhookReplayGuard {

    private static final long DEFAULT_TTL_SECONDS = 300;
    private static final int DEFAULT_MAX_ENTRIES = 10_000;

    private final Map<String, Long> seen = new ConcurrentHashMap<>();
    private final long ttlSeconds;
    private final int maxEntries;

    public WebhookReplayGuard() {
        this(DEFAULT_TTL_SECONDS, DEFAULT_MAX_ENTRIES);
    }

    public WebhookReplayGuard(long ttlSeconds, int maxEntries) {
        this.ttlSeconds = ttlSeconds;
        this.maxEntries = maxEntries;
    }

    /**
     * Records the id if it has not been seen within the TTL.
     *
     * @return true if the id is new (request may proceed), false if it is a replay
     */
    public synchronized boolean tryAccept(String responseId) {
        if (responseId == null || responseId.isBlank()) {
            // No id to key on: cannot detect a replay, allow the request.
            return true;
        }
        long now = Instant.now().getEpochSecond();
        purgeExpired(now);
        Long previous = seen.get(responseId);
        if (previous != null && now - previous <= ttlSeconds) {
            return false;
        }
        if (seen.size() >= maxEntries) {
            evictOldest();
        }
        seen.put(responseId, now);
        return true;
    }

    private void purgeExpired(long now) {
        Iterator<Map.Entry<String, Long>> it = seen.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Long> e = it.next();
            if (now - e.getValue() > ttlSeconds) {
                it.remove();
            }
        }
    }

    private void evictOldest() {
        String oldestKey = null;
        long oldest = Long.MAX_VALUE;
        for (Map.Entry<String, Long> e : seen.entrySet()) {
            if (e.getValue() < oldest) {
                oldest = e.getValue();
                oldestKey = e.getKey();
            }
        }
        if (oldestKey != null) {
            seen.remove(oldestKey);
        }
    }

    /** Current number of tracked ids (for tests). */
    public synchronized int size() {
        return seen.size();
    }
}
