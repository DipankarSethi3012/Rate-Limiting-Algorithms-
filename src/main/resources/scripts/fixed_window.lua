-- KEYS[1] = rate limit key (e.g., rl:fw:127.0.0.1:2948271)
-- ARGV[1] = max allowed requests (limit)
-- ARGV[2] = window duration in seconds (TTL)

local key = KEYS[1]
local limit = tonumber(ARGV[1])
local window = tonumber(ARGV[2])

local current = redis.call('INCR', key)

if current == 1 then
    redis.call('EXPIRE', key, window)
end

if current > limit then
    return {0, 0}
end

return {1, limit - current}
