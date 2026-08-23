package com.shashanksola.service;

import com.shashanksola.core.RateLimiter;
import com.shashanksola.model.RateLimiterAlgorithm;
import com.shashanksola.model.RateLimiterResult;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class RateLimiterManager {

    private final Map<RateLimiterAlgorithm, RateLimiter> limiters = new EnumMap<>(RateLimiterAlgorithm.class);
    private volatile RateLimiterAlgorithm activeAlgorithm = RateLimiterAlgorithm.TOKEN_BUCKET;

    public RateLimiterManager(List<RateLimiter> rateLimiterList) {
        for (RateLimiter limiter : rateLimiterList) {
            limiters.put(limiter.getAlgorithm(), limiter);
        }
    }

    public RateLimiterResult<?> allowRequest(String clientKey) {
        RateLimiter limiter = limiters.get(activeAlgorithm);

        if (limiter == null) {
            return RateLimiterResult.error(429, "Selected Rate Limiter Algorithm not Implemented", "Fallback", 0L, 0L, (System.currentTimeMillis() / 1000) + 60);
        }

        return limiter.allowRequest(clientKey);
    }

    public RateLimiterAlgorithm getActiveAlgorithm() {
        return activeAlgorithm;
    }

    public void setActiveAlgorithm(RateLimiterAlgorithm algorithm) {
        this.activeAlgorithm = algorithm;
    }
}
