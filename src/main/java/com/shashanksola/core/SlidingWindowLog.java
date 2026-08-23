package com.shashanksola.core;

import com.shashanksola.model.RateLimiterAlgorithm;
import com.shashanksola.model.RateLimiterResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SlidingWindowLog implements RateLimiter {
    private final long capacity;
    private final long windowSizeInSeconds;
    private final ConcurrentHashMap<String, Deque<Long>> userLogs = new ConcurrentHashMap<>();

    SlidingWindowLog(@Value("${rate-limiter.capacity}") long capacity, @Value("${rate-limiter.window-size}") long windowSizeInSeconds) {
        this.capacity = capacity;
        this.windowSizeInSeconds = windowSizeInSeconds;
    }

    public RateLimiterAlgorithm getAlgorithm() {
        return RateLimiterAlgorithm.SLIDING_WINDOW_LOG;
    }

    public RateLimiterResult<?> allowRequest(String clientKey) {
        long now = System.currentTimeMillis();
        long windowStart = now - (windowSizeInSeconds*1000);

        Deque<Long> log = userLogs.computeIfAbsent(clientKey, k -> new ArrayDeque<>());

        synchronized (log) {
            while (!log.isEmpty() && log.peekFirst() <= windowStart) {
                log.pollFirst();
            }

            long resetTimestamp = (now / 1000) + windowSizeInSeconds;

            if (log.size() < capacity) {
                log.addLast(now);

                long remaining = capacity - log.size();
                return RateLimiterResult.allowed(200, "Allowed", null, capacity, remaining, resetTimestamp);
            } else {
                long oldestTimestamp = log.peekFirst();
                long retryAfterSeconds = (long) Math.ceil(((oldestTimestamp + (windowSizeInSeconds * 1000)) - now) / 1000.0);
                return RateLimiterResult.rateLimited("Rate limit exceeded", Math.max(1, retryAfterSeconds), capacity, 0L, resetTimestamp);
            }
        }
    }
}
