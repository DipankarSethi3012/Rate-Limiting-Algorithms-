-- KEYS[1] = rate limit key (e.g., rl:lb:127.0.0.1)
-- ARGV[1] = bucket capacity (limit)
-- ARGV[2] = leak rate in requests per second (limit / windowSeconds)
-- ARGV[3] = current timestamp in milliseconds (nowMs)

local key = KEYS[1]
local capacity = tonumber(ARGV[1])
local leakRatePerSec = tonumber(ARGV[2])
local nowMs = tonumber(ARGV[3])

-- 1. Read current water level and last leak timestamp
local data = redis.call('HMGET', key, 'water', 'last_leak')
local water = tonumber(data[1]) or 0
local lastLeak = tonumber(data[2]) or nowMs

-- 2. Calculate how much water leaked since the last request
local elapsedSec = math.max(0, (nowMs - lastLeak) / 1000.0)
local leaked = elapsedSec * leakRatePerSec
water = math.max(0, water - leaked)

-- 3. Reject if adding 1 unit of water overflows the bucket
if water + 1 > capacity then
    return {0, 0}
end

-- 4. Add 1 unit of water, save state, and refresh TTL
water = water + 1
redis.call('HSET', key, 'water', tostring(water), 'last_leak', tostring(nowMs))

local ttl = math.max(1, math.ceil(capacity / leakRatePerSec) * 2)
redis.call('EXPIRE', key, ttl)

return {1, math.floor(capacity - water)}
