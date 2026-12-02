-- 原子固定窗口限流脚本
-- KEYS[1]: 限流 Key (如 api:rate:{ak}:{method}:{path})
-- ARGV[1]: 窗口过期时间（秒）
-- ARGV[2]: 窗口内最大允许请求数
-- 返回值: >=0 表示放行且为剩余可用次数；-1 表示已触发限流
local current = redis.call('INCR', KEYS[1])
if current == 1 then
    redis.call('EXPIRE', KEYS[1], tonumber(ARGV[1]))
end
local maxRequests = tonumber(ARGV[2])
if current > maxRequests then
    return -1
end
return maxRequests - current
