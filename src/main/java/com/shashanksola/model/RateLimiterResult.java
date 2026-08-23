package com.shashanksola.model;

import java.time.LocalDateTime;

public class RateLimiterResult<T> {
    private final boolean allowed;
    private final int status;
    private final String message;
    private final LocalDateTime timestamp;

    private final T data;

    private final String errorCode;
    private final Long retryAfterSeconds;
    private final Long limit;
    private final Long remainingTokens;
    private final Long resetTimestamp;
        

    private RateLimiterResult(boolean allowed, int status, String message, T data, String errorCode, Long retryAfterSeconds, Long limit, Long remainingTokens, Long resetTimestamp) {
        this.allowed = allowed;
        this.status = status;
        this.message = message;
        this.timestamp = LocalDateTime.now();
        this.data = data;
        this.errorCode = errorCode;
        this.retryAfterSeconds = retryAfterSeconds;
        this.limit = limit;
        this.remainingTokens = remainingTokens;
        this.resetTimestamp = resetTimestamp;
    }

    public static <T> RateLimiterResult<T> allowed(int status, String message, T data, Long limit, Long remainingTokens, Long resetTimestamp) {
        return new RateLimiterResult<>(true, status, message, data, null, null, limit, remainingTokens, resetTimestamp);
    }

    public static <T> RateLimiterResult<T> error(int status, String errorCode, String message, Long limit, Long remainingTokens, Long resetTimestamp) {
        return new RateLimiterResult<>(false, status, message, null, errorCode, null, limit, remainingTokens, resetTimestamp);
    }

    public static <T> RateLimiterResult<T> rateLimited(String message, long retryAfterSeconds, Long limit, Long remainingTokens, Long resetTimestamp) {
        return new RateLimiterResult<>(false, 429, message, null, "TOO_MANY_REQUESTS", retryAfterSeconds, limit, remainingTokens, resetTimestamp);
    }

    public boolean isAllowed() { return allowed; }
    public int getStatus() { return status; }
    public String getMessage() { return message; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public T getData() { return data; }
    public String getErrorCode() { return errorCode; }
    public Long getRetryAfterSeconds() { return retryAfterSeconds; }
    public Long getLimit() { return limit; }
    public Long getRemainingTokens() { return remainingTokens; }
    public Long getResetTimestamp() { return resetTimestamp; }
}
