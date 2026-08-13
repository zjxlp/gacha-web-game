-- KEYS[1] = 库存key，如 "seckill:stock:1"
-- ARGV[1] = 扣减数量，如 "1"

local stock = redis.call('GET',KEYS[1])
-- key不存在
if not stock then
    return -1
end
local num = tonumber(stock)
-- 储存的内容不是合法数字
if num == nil then
    return -1
end
-- local need = tonumber(ARGV[1])
if num < 1 then
    return 0
end
redis.call("DECRBY",KEYS[1],1)
return 1