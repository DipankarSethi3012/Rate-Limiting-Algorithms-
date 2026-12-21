package com.ratelimiting.ratelimiter.model;

public record RateLimitResult(
        boolean allowed,
        long remaining,
        long resetAfterSeconds
) {}
