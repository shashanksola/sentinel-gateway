package com.shashanksola.core;

import com.shashanksola.model.RateLimiterAlgorithm;
import com.shashanksola.model.RateLimiterResult;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class FixedWindow implements RateLimiter {
    private static class Window {
        long windowId;
        long requestCount;

        Window(long windowId) {
            this.windowId = windowId;
            this.requestCount = 0;
        }
    }

    private final long capacity;
    private final long windowSizeInSeconds;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    FixedWindow(
            @Value("${rate-limiter.capacity}") long capacity,
            @Value("${rate-limiter.window-size}") long windowSizeInSeconds
    ) {
        this.capacity = capacity;
        this.windowSizeInSeconds = windowSizeInSeconds;
    }

    public RateLimiterAlgorithm getAlgorithm() {
        return RateLimiterAlgorithm.FIXED_WINDOW_COUNTING;
    }

    public RateLimiterResult<?> allowRequest(String clientKey) {
        long now = System.currentTimeMillis();
        long currentWindowId = now / (1000 * windowSizeInSeconds);

        Window window = windows.computeIfAbsent(clientKey, k -> new Window(currentWindowId));

        synchronized (window) {
            if (window.windowId != currentWindowId) {
                window.windowId = currentWindowId;
                window.requestCount = 0;
            }

            long resetTimestamp = (currentWindowId + 1) * windowSizeInSeconds;

            if (window.requestCount < capacity) {
                window.requestCount++;
                return RateLimiterResult.allowed(200, "Allowed", null, capacity, capacity - window.requestCount, resetTimestamp);
            } else {
                long windowEndTimestamp = (currentWindowId + 1) * windowSizeInSeconds * 1000;
                long retryAfterSeconds = (long) Math.ceil((windowEndTimestamp - now) / 1000.0);
                return RateLimiterResult.rateLimited("Rate limit exceeded", retryAfterSeconds, capacity, 0L, resetTimestamp);
            }
        }
    }
}
