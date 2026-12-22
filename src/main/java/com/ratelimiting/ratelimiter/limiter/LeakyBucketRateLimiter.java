package com.ratelimiting.ratelimiter.limiter;

import com.ratelimiting.ratelimiter.model.RateLimitResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service("leakyBucket")
public class LeakyBucketRateLimiter implements RateLimiter {

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<List> leakyBucketScript;

    public LeakyBucketRateLimiter(
            StringRedisTemplate redisTemplate,
            @Qualifier("leakyBucketScript") DefaultRedisScript<List> leakyBucketScript) {
        this.redisTemplate = redisTemplate;
        this.leakyBucketScript = leakyBucketScript;
    }

    @Override
    public RateLimitResult isAllowed(String key, int limit, int windowSeconds) {
        long nowMs = Instant.now().toEpochMilli();
        double leakRatePerSec = (double) limit / windowSeconds;
        long retryAfterSeconds = Math.max(1L, (long) Math.ceil(1.0 / leakRatePerSec));

        String redisKey = "rl:lb:" + key;

        @SuppressWarnings("unchecked")
        List<Long> result = redisTemplate.execute(
                leakyBucketScript,
                List.of(redisKey),                  // KEYS[1]
                String.valueOf(limit),              // ARGV[1]
                String.valueOf(leakRatePerSec),     // ARGV[2]
                String.valueOf(nowMs)               // ARGV[3]
        );

        if (result == null || result.size() < 2) {
            return new RateLimitResult(true, limit, retryAfterSeconds);
        }

        boolean allowed = result.get(0) == 1L;
        long remaining = result.get(1);
        return new RateLimitResult(allowed, remaining, retryAfterSeconds);
    }
}
