-- KEYS[1] = rate limit key (e.g., rl:tb:127.0.0.1)
-- ARGV[1] = bucket capacity (limit)
-- ARGV[2] = refill rate in tokens per second (limit / windowSeconds)
-- ARGV[3] = current timestamp in milliseconds (nowMs)

local key = KEYS[1]
local capacity = tonumber(ARGV[1])
local refillRatePerSec = tonumber(ARGV[2])
local nowMs = tonumber(ARGV[3])

-- 1. Read current tokens and last refill timestamp
local data = redis.call('HMGET', key, 'tokens', 'last_refill')
local tokens = tonumber(data[1])
local lastRefill = tonumber(data[2])

-- 2. Initialize full bucket on first request, otherwise lazily refill
if not tokens then
    tokens = capacity
    lastRefill = nowMs
else
    local elapsedSec = math.max(0, (nowMs - lastRefill) / 1000.0)
    local refilled = elapsedSec * refillRatePerSec
    tokens = math.min(capacity, tokens + refilled)
end

-- 3. Reject if fewer than 1 full token is available
if tokens < 1 then
    return {0, 0}
end

-- 4. Consume 1 token, save state, and refresh TTL
tokens = tokens - 1
redis.call('HSET', key, 'tokens', tostring(tokens), 'last_refill', tostring(nowMs))

local ttl = math.max(1, math.ceil(capacity / refillRatePerSec) * 2)
redis.call('EXPIRE', key, ttl)

return {1, math.floor(tokens)}
