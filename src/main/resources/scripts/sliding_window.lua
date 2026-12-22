-- KEYS[1] = rate limit key (e.g., rl:sw:127.0.0.1)
-- ARGV[1] = max allowed requests (limit)
-- ARGV[2] = window size in milliseconds (windowMs)
-- ARGV[3] = current timestamp in milliseconds (nowMs)
-- ARGV[4] = unique request ID (prevents collisions within the same millisecond)

local key = KEYS[1]
local limit = tonumber(ARGV[1])
local windowMs = tonumber(ARGV[2])
local nowMs = tonumber(ARGV[3])
local requestId = ARGV[4]

-- 1. Evict timestamps outside the rolling window
redis.call('ZREMRANGEBYSCORE', key, 0, nowMs - windowMs)

-- 2. Count remaining valid requests
local current = redis.call('ZCARD', key)

if current >= limit then
    return {0, 0}
end

-- 3. Record this request and refresh the key's TTL
redis.call('ZADD', key, nowMs, requestId)
redis.call('PEXPIRE', key, windowMs)

return {1, limit - current - 1}
