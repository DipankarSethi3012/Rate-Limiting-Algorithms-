package com.ratelimiting.ratelimiter.limiter;

import com.ratelimiting.ratelimiter.model.RateLimitResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service("tokenBucket")
public class TokenBucketRateLimiter implements RateLimiter {

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<List> tokenBucketScript;

    public TokenBucketRateLimiter(
            StringRedisTemplate redisTemplate,
            @Qualifier("tokenBucketScript") DefaultRedisScript<List> tokenBucketScript) {
        this.redisTemplate = redisTemplate;
        this.tokenBucketScript = tokenBucketScript;
    }

    @Override
    public RateLimitResult isAllowed(String key, int limit, int windowSeconds) {
        long nowMs = Instant.now().toEpochMilli();
        double refillRatePerSec = (double) limit / windowSeconds;
        long retryAfterSeconds = Math.max(1L, (long) Math.ceil(1.0 / refillRatePerSec));

        String redisKey = "rl:tb:" + key;

        @SuppressWarnings("unchecked")
        List<Long> result = redisTemplate.execute(
                tokenBucketScript,
                List.of(redisKey),                  // KEYS[1]
                String.valueOf(limit),              // ARGV[1]
                String.valueOf(refillRatePerSec),   // ARGV[2]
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
