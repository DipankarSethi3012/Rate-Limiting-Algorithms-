package com.ratelimiting.ratelimiter.limiter;

import com.ratelimiting.ratelimiter.model.RateLimitResult;

public interface RateLimiter {
    RateLimitResult isAllowed(String key, int limit, int windowSeconds);
}
