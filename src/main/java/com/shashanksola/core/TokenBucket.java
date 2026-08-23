package com.shashanksola.core;

import com.shashanksola.model.RateLimiterAlgorithm;
import com.shashanksola.model.RateLimiterResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class TokenBucket implements RateLimiter {
    private static class Bucket {
        long tokens;
        long lastRefillTimestamp;

        Bucket(long maxCapacity) {
            this.tokens = maxCapacity;
            this.lastRefillTimestamp = System.currentTimeMillis();
        }
    }

    private final long capacity;
    private final long refillRatePerSecond;
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    public TokenBucket(
            @Value("${rate-limiter.capacity}") long capacity,
            @Value("${rate-limiter.refill-rate}") long refillRatePerSecond
    ) {
        this.capacity = capacity;
        this.refillRatePerSecond = refillRatePerSecond;
    }

    @Override
    public RateLimiterAlgorithm getAlgorithm() {
        return RateLimiterAlgorithm.TOKEN_BUCKET;
    }

    public RateLimiterResult<?> allowRequest(String clientKey) {
        Bucket bucket = buckets.computeIfAbsent(clientKey, k-> new Bucket(capacity));

        synchronized (bucket) {
            long now = System.currentTimeMillis();

            double elapsedTime = (now - bucket.lastRefillTimestamp) / 1000.0;

            long tokensToAdd = (long) (elapsedTime * refillRatePerSecond);

            if (tokensToAdd > 0) {
                bucket.tokens = Math.min(capacity, bucket.tokens + tokensToAdd);
                bucket.lastRefillTimestamp = now;
            }

            long resetTimestamp = (now / 1000) + (long) Math.ceil((capacity - bucket.tokens) / (double) refillRatePerSecond);

            if (bucket.tokens >= 1) {
                bucket.tokens--;
                return RateLimiterResult.allowed(200, "Allowed", null, capacity, bucket.tokens, resetTimestamp);
            } else {
                long retryAfterSeconds = (long) Math.ceil((1.0 - bucket.tokens) / refillRatePerSecond);
                return RateLimiterResult.rateLimited("Rate limit exceeded", retryAfterSeconds, capacity, bucket.tokens, resetTimestamp);
            }
        }
    }
}
