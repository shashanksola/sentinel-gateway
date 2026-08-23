package com.shashanksola.model;

public enum RateLimiterAlgorithm {
    TOKEN_BUCKET,
    LEAKY_BUCKET,
    FIXED_WINDOW_COUNTING,
    SLIDING_WINDOW_LOG,
    SLIDING_WINDOW_COUNTING
}
