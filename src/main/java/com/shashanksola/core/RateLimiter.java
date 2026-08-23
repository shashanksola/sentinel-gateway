package com.shashanksola.core;

import com.shashanksola.model.RateLimiterAlgorithm;
import com.shashanksola.model.RateLimiterResult;

public interface RateLimiter {
    RateLimiterResult<?> allowRequest(String clientKey);
    RateLimiterAlgorithm getAlgorithm();
}
