package com.ratelimiting.ratelimiter.limiter;

import com.ratelimiting.ratelimiter.model.RateLimitResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service("slidingWindow")
public class SlidingWindowRateLimiter implements RateLimiter {

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<List> slidingWindowScript;

    public SlidingWindowRateLimiter(
            StringRedisTemplate redisTemplate,
            @Qualifier("slidingWindowScript") DefaultRedisScript<List> slidingWindowScript) {
        this.redisTemplate = redisTemplate;
        this.slidingWindowScript = slidingWindowScript;
    }

    @Override
    public RateLimitResult isAllowed(String key, int limit, int windowSeconds) {
        long nowMs = Instant.now().toEpochMilli();
        long windowMs = windowSeconds * 1000L;
        String requestId = UUID.randomUUID().toString();

        String redisKey = "rl:sw:" + key;

        @SuppressWarnings("unchecked")
        List<Long> result = redisTemplate.execute(
                slidingWindowScript,
                List.of(redisKey),              // KEYS[1]
                String.valueOf(limit),          // ARGV[1]
                String.valueOf(windowMs),       // ARGV[2]
                String.valueOf(nowMs),          // ARGV[3]
                requestId                       // ARGV[4]
        );

        if (result == null || result.size() < 2) {
            return new RateLimitResult(true, limit, windowSeconds);
        }

        boolean allowed = result.get(0) == 1L;
        long remaining = result.get(1);
        return new RateLimitResult(allowed, remaining, windowSeconds);
    }
}
