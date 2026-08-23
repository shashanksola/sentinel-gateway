package com.shashanksola.core;

import com.shashanksola.model.RateLimiterAlgorithm;
import com.shashanksola.model.RateLimiterResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class SlidingWindowCounter implements RateLimiter {

    private static class CounterState {
        long currentWindowId;
        long currentCount;
        long prevCount;

        CounterState(long windowId) {
            this.currentWindowId = windowId;
            this.currentCount = 0;
            this.prevCount = 0;
        }
    }

    private final long capacity;
    private final long windowSizeInSeconds;
    private final ConcurrentHashMap<String, CounterState> userCounters = new ConcurrentHashMap<>();

    public SlidingWindowCounter(
            @Value("${rate-limiter.capacity}") long capacity,
            @Value("${rate-limiter.window-size}") long windowSizeInSeconds
    ) {
        this.capacity = capacity;
        this.windowSizeInSeconds = windowSizeInSeconds;
    }

    @Override
    public RateLimiterAlgorithm getAlgorithm() {
        return RateLimiterAlgorithm.SLIDING_WINDOW_COUNTING;
    }

    @Override
    public RateLimiterResult<?> allowRequest(String clientKey) {
        long now = System.currentTimeMillis();
        long windowSizeMs = windowSizeInSeconds * 1000;
        long currentWindowId = now / windowSizeMs;

        CounterState state = userCounters.computeIfAbsent(clientKey, k -> new CounterState(currentWindowId));

        synchronized (state) {
            if (currentWindowId > state.currentWindowId) {
                if (currentWindowId == state.currentWindowId + 1) {
                    state.prevCount = state.currentCount;
                } else {
                    state.prevCount = 0;
                }
                state.currentCount = 0;
                state.currentWindowId = currentWindowId;
            }

            long timeIntoCurrentWindowMs = now % windowSizeMs;
            double currentWeight = timeIntoCurrentWindowMs / (double) windowSizeMs;
            double previousWeight = 1.0 - currentWeight;

            long estimatedCount = (long) Math.floor((state.prevCount * previousWeight) + state.currentCount);
            long resetTimestamp = (currentWindowId + 1) * windowSizeInSeconds;

            if (estimatedCount < capacity) {
                state.currentCount++;
                long remaining = capacity - (estimatedCount + 1);
                return RateLimiterResult.allowed(200, "Allowed", null, capacity, Math.max(0, remaining), resetTimestamp);
            } else {
                long retryAfterSeconds = (long) Math.ceil((windowSizeMs - timeIntoCurrentWindowMs) / 1000.0);
                return RateLimiterResult.rateLimited("Rate limit exceeded", Math.max(1, retryAfterSeconds), capacity, 0L, resetTimestamp);
            }
        }
    }
}
