-- Один вызов атомарно обновляет историю просмотров и общий рейтинг.
local ranking = KEYS[1]
local action, material, event = ARGV[1], ARGV[2], ARGV[3]
local time = redis.call('TIME')
local now = time[1] * 1000 + math.floor(time[2] / 1000)

local function refresh(id)
    local history = 'views:' .. id
    redis.call('ZREMRANGEBYSCORE', history, '-inf', now - 3600000)
    local count = redis.call('ZCARD', history)
    if count == 0 then
        redis.call('ZREM', ranking, id)
    else
        redis.call('ZADD', ranking, count, id)
    end
end

if action == 'view' then
    local history = 'views:' .. material
    redis.call('ZADD', history, now, event)
    redis.call('EXPIRE', history, 3600)
    refresh(material)
    redis.call('EXPIRE', ranking, 3600)
elseif action == 'delete' then
    redis.call('DEL', 'views:' .. material)
    redis.call('ZREM', ranking, material)
else
    -- С момента последнего запроса часть просмотров могла устареть.
    for _, id in ipairs(redis.call('ZRANGE', ranking, 0, -1)) do
        refresh(id)
    end
    return redis.call('ZREVRANGE', ranking, 0, 9, 'WITHSCORES')
end
return {}
