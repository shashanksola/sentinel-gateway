package com.shashanksola.core;

import com.shashanksola.model.RateLimiterAlgorithm;
import com.shashanksola.model.RateLimiterResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class LeakyBucket implements RateLimiter {
    private static class Bucket {
        double currentWaterLevel;
        long lastLeakTimestamp;

        Bucket(double currentWaterLevel) {
            this.currentWaterLevel = currentWaterLevel;
            this.lastLeakTimestamp = System.currentTimeMillis();
        }
    }

    private final Long capacity;
    private final Long leakagePerSecond;
    private final ConcurrentHashMap<String, LeakyBucket.Bucket> buckets = new ConcurrentHashMap<>();
    LeakyBucket(
            @Value("${rate-limiter.capacity}") Long capacity,
            @Value("${rate-limiter.refill-rate}") Long leakagePerSecond
    ) {
        this.capacity = capacity;
        this.leakagePerSecond = leakagePerSecond;
    }

    public RateLimiterAlgorithm getAlgorithm() {
        return RateLimiterAlgorithm.LEAKY_BUCKET;
    }

    public RateLimiterResult<?> allowRequest(String clientKey) {
        Bucket bucket = buckets.computeIfAbsent(clientKey, k -> new Bucket(0));

        synchronized (bucket) {
            long now = System.currentTimeMillis();

            double elapsedSeconds = (now - bucket.lastLeakTimestamp) / 1000.0;

            double waterLeaked = elapsedSeconds * leakagePerSecond;

            bucket.currentWaterLevel = Math.max(0, bucket.currentWaterLevel - waterLeaked);
            bucket.lastLeakTimestamp = now;

            long resetTimestamp = (now / 1000) + (long) Math.ceil(bucket.currentWaterLevel / (double) leakagePerSecond);

            if (bucket.currentWaterLevel + 1 <= capacity) {
                bucket.currentWaterLevel++;
                return RateLimiterResult.allowed(200, "Allowed", null, capacity, capacity - (long) bucket.currentWaterLevel, resetTimestamp);
            } else {
                long retryAfterSeconds = (long) Math.ceil(1.0 / leakagePerSecond);
                return RateLimiterResult.rateLimited("Rate limit exceeded", retryAfterSeconds, capacity, capacity - (long) bucket.currentWaterLevel, resetTimestamp);
            }
        }
    }
}
