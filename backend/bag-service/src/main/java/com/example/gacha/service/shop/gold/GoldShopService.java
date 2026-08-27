package com.example.gacha.service.shop.gold;

import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.core.io.ClassPathResource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import java.util.Collections;
import java.time.Duration;
import java.time.LocalDateTime;

import com.example.gacha.domain.dto.GoldShopItemDTO;
import com.example.gacha.domain.dto.goldShop.BuyDTO;
import com.example.gacha.domain.entity.ItemDef;
import com.example.gacha.domain.entity.GoldShopItem;
import com.example.gacha.domain.entity.UserBag;
import com.example.gacha.mapper.GoldShopItemMapper;
import com.example.gacha.mapper.ItemDefMapper;
import com.example.gacha.mapper.UserBagMapper;
import com.example.gacha.domain.mq.CacheMessage;
import com.example.gacha.domain.mq.goldShop.MessageService;
import com.example.gacha.domain.entity.goldShop.GoldShopOrderEntity;
import com.example.gacha.client.AuthInternalClient;



@Service
public class GoldShopService {
    private static final Logger log = LoggerFactory.getLogger(GoldShopService.class);
    private final GoldShopItemMapper goldShopItemMapper;
    private final ItemDefMapper itemDefMapper;
    private final UserBagMapper userBagMapper;
    private final ItemBloomFilter itemBloomFilter;
    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> deductStockScript;
    private final MessageService messageService;
    private final AuthInternalClient authInternalClient;
    private final RabbitTemplate rabbitTemplate;

    
    public GoldShopService(GoldShopItemMapper goldShopItemMapper, ItemDefMapper itemDefMapper, UserBagMapper userBagMapper, ItemBloomFilter itemBloomFilter, RedisTemplate<String, Object> redisTemplate, MessageService messageService, AuthInternalClient authInternalClient, RabbitTemplate rabbitTemplate) {
        
        this.goldShopItemMapper = goldShopItemMapper;
        this.itemDefMapper = itemDefMapper;
        this.userBagMapper = userBagMapper;
        this.itemBloomFilter = itemBloomFilter;
        this.redisTemplate = redisTemplate;
        this.messageService = messageService;
        this.authInternalClient = authInternalClient;
        this.rabbitTemplate = rabbitTemplate;

            this.deductStockScript = new DefaultRedisScript<>();
            this.deductStockScript.setLocation(new ClassPathResource("scripts/deduct_stock.lua"));
            this.deductStockScript.setResultType(Long.class);
    }

    // 背包缓存 KEY：跟 BagService.getBagKey 保持完全一致，否则删缓存漏删
    private String getBagKey(Long userId) {
        return "userBag:" + userId;
    }

    /**
     * 清理用户背包 Redis 缓存（Cache Aside 写后双删）：
     * ① 同步 redisTemplate.delete 立刻清（让下次 BagService.getUserBag 直接查 MySQL 回填）
     * ② 发 MQ CacheMessage.delete 异步兜底（防并发双写竞态：另一个线程刚查了 MySQL 正在写回旧缓存）
     * 任何一步失败都吞异常，绝不影响主购买流程（最多下次打开背包重新从 MySQL 拉，只是多一次 DB 访问）
     */
    private void invalidateUserBagCache(Long uid) {
        final String bagKey = getBagKey(uid);
        try {
            redisTemplate.delete(bagKey);
            log.debug("purchase 同步清背包缓存 uid={} bagKey={}", uid, bagKey);
        } catch (Exception e) {
            log.warn("purchase 同步清背包缓存失败，忽略（用户下次开背包重查 MySQL）uid={}", uid, e);
        }
        try {
            rabbitTemplate.convertAndSend("bag-cache-exchange", "bag.cache.set", CacheMessage.delete(bagKey));
        } catch (Exception e) {
            log.warn("purchase 发 MQ 删背包缓存失败，忽略 uid={}", uid, e);
        }
    }

    public List<GoldShopItemDTO> getGoldShopItems() {
        List<GoldShopItemDTO> goldShopItemDTO = new ArrayList<>();
        List<GoldShopItem> goldShopItemEntity = goldShopItemMapper.findAll();

        for (GoldShopItem item : goldShopItemEntity) {
            GoldShopItemDTO TempDTO = new GoldShopItemDTO();
            ItemDef itemDef = itemDefMapper.findById(item.getItemId());

            TempDTO.setItemId(item.getItemId());
            TempDTO.setPrice(item.getSeckillPrice());
            TempDTO.setQuantity(item.getQuantity());
            TempDTO.setName(itemDef != null ? itemDef.getName() : "未知物品");
            TempDTO.setIcon(itemDef != null ? itemDef.getIconUrl() : "🧪");
            TempDTO.setOriginalPrice(itemDef != null ? itemDef.getPrice() : item.getSeckillPrice());
            TempDTO.setDescription(itemDef != null ? itemDef.getDescription() : "");
            
            goldShopItemDTO.add(TempDTO);
        }
        return goldShopItemDTO;
    }

    //防御性兜底，防止redis故障，从mysql当中取回商品详情
    public void getFromMySQL(Long itemId) {
        String lockKey = "lock:item:" + itemId;
    
        // 1. 尝试加锁（设置过期时间防止死锁）
        Boolean locked = redisTemplate.opsForValue()
            .setIfAbsent(lockKey, "1", Duration.ofSeconds(10));
    
        if (Boolean.TRUE.equals(locked)) {
            try {
            // 2. 双重检查：拿到锁后再查一次 Redis
                String itemKey = "item:stock:" + itemId;
                Object stock = redisTemplate.opsForValue().get(itemKey);
                if (stock != null) {
                    return; // 其他线程已经回写好了
                }
            
                // 3. 从 MySQL 查询
                long item = goldShopItemMapper.getStock(itemId);
                if (item != 0L) {
                    // 4. 回写 Redis
                    redisTemplate.opsForValue().set(itemKey, item);
                }
            } finally {
                // 5. 释放锁
                redisTemplate.delete(lockKey);
            }
        } else {

                // 没拿到锁，不 sleep，直接短暂自旋查几次 Redis
                String itemKey = "item:stock:" + itemId;
                for (int i = 0; i < 3; i++) {
                Object stock = redisTemplate.opsForValue().get(itemKey);
                if (stock != null) return;
                try { Thread.sleep(10); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                }
                // 还是空，走降级直接查 MySQL
                long item = goldShopItemMapper.getStock(itemId);
                if (item != 0L) redisTemplate.opsForValue().set(itemKey, item);

            // // 没拿到锁，等待后重试 Redis
            // try {
            //     Thread.sleep(100);
            //     String itemKey = "item:stock:" + itemId;
            //     Object stock = redisTemplate.opsForValue().get(itemKey);
            //     if (stock == null) {
            //         // 重试一次还是空，直接查 MySQL（降级）
            //         long item = goldShopItemMapper.getStock(itemId);
            //         if (item != 0L) {
            //             redisTemplate.opsForValue().set("item:stock:" + itemId, item);
            //         }
            //     }
            // } catch (InterruptedException e) {
            //     Thread.currentThread().interrupt();
            // }
        }
    }

    /**
     * Redis 库存回滚兜底（扣金币或进背包失败时，把 Lua 脚本扣掉的 Redis 库存加回去，防止"没买到但是 Redis 库存少了1"）
     */
    private void rollbackRedisStock(Long goldShopRowId) {
        try {
            String itemKey = "item:stock:" + goldShopRowId;
            redisTemplate.opsForValue().increment(itemKey, 1L);
        } catch (Exception ignore) {
            // Redis 故障时回滚失败，不抛错打断主流程，下次 getFromMySQL 兜底同步就好
        }
    }

    @Transactional  //保证数据库操作的原子性（扣金币 + 加背包 + 订单状态，任意一步失败全回滚）
    public Map<String, Object> purchase(BuyDTO buyDTO, String userIdStr) {
        Map<String, Object> resp = new HashMap<>();

        // 1. 布隆过滤器：商品（秒杀行 id）不存在直接拒
        Long shopRowId = buyDTO.getItemId(); // 注意：这里是 gold_shop_items.id（秒杀行主键），不是 item_def.id
        if (!itemBloomFilter.mightContain(shopRowId)) {
            resp.put("code", 1);
            resp.put("message", "商品不存在");
            return resp;
        }

        final Long uid = Long.parseLong(userIdStr);
        final String redisItemKey = "item:stock:" + shopRowId;

        // 2. Redis Lua 原子扣 Redis 库存（只有 Redis 扣成功才继续走后面的钱/背包 MySQL 事务）
        Long result = redisTemplate.execute(
            deductStockScript,
            Collections.singletonList(redisItemKey)
        );
        if (result == null) result = -1L;

        if (result < 0) {
            // Redis key 丢了 → 从 MySQL 回灌一次再重试一次（最多 1 次，避免无限递归）
            getFromMySQL(shopRowId);
            Long retry = redisTemplate.execute(deductStockScript, Collections.singletonList(redisItemKey));
            if (retry == null || retry < 0) {
                resp.put("code", 2);
                resp.put("message", "系统繁忙（库存缓存异常），请稍后再试");
                return resp;
            }
            if (retry == 0L) {
                resp.put("code", 3);
                resp.put("message", "手慢啦，库存不足");
                return resp;
            }
        } else if (result == 0L) {
            resp.put("code", 3);
            resp.put("message", "手慢啦，库存不足");
            return resp;
        }

        // 3. ✅ 查真实秒杀价 & 真实 item_def.id（**绝对不信任前端传的 buyDTO.price，防止抓包改 1 金币白嫖**）
        GoldShopItem shopRow = goldShopItemMapper.findShopItemById(shopRowId);
        if (shopRow == null) {
            rollbackRedisStock(shopRowId);
            resp.put("code", 1);
            resp.put("message", "商品已下架");
            return resp;
        }
        final int realPrice = shopRow.getSeckillPrice() != null ? shopRow.getSeckillPrice() : 0;
        final Long realItemDefId = shopRow.getItemId(); // 进背包用：指向 item_def.id
        final Integer boundFlag = shopRow.getIsBound() != null ? shopRow.getIsBound() : 1; // 商城买的默认绑定

        ItemDef itemDef = itemDefMapper.findById(realItemDefId);
        final String itemName = itemDef != null ? itemDef.getName() : "未知物品";

        // 4. ✅ 走内部服务间 HTTP 调 auth-service 原子扣金币（auth-service 连的是 auth_db.app_user，bag-service 没权限跨库）
        Map<String, Object> deductResp = authInternalClient.deductGold(uid, realPrice);
        int newGold = 0;
        if (!Boolean.TRUE.equals(deductResp.get("ok"))) {
            rollbackRedisStock(shopRowId);
            Integer code = deductResp.get("code") == null ? 5 : Integer.parseInt(deductResp.get("code").toString());
            String reason = deductResp.get("reason") == null ? "金币不足" : deductResp.get("reason").toString();
            Object cur = deductResp.get("current_gold");
            String shortfallMsg;
            if (cur != null) {
                int curGold = Integer.parseInt(cur.toString());
                shortfallMsg = "还差 " + Math.max(0, realPrice - curGold) + " 金币哦～（当前 " + curGold + "）";
            } else {
                shortfallMsg = "当前还差 " + realPrice + " 金币哦～";
            }
            resp.put("code", code == 99 ? 9 : 5);
            resp.put("message", (code == 99 ? reason + "，" : "") + shortfallMsg);
            return resp;
        }
        if (deductResp.get("new_balance") != null) {
            newGold = Integer.parseInt(deductResp.get("new_balance").toString());
        } else {
            newGold = authInternalClient.getGold(uid);
        }

        // 5. ✅ 进背包（UPSERT：已有就数据库原子 +1，没有就新建一行 INSERT）
        // 注意：user_bag.id 已开启 AUTO_INCREMENT + MyBatis @Options(useGeneratedKeys)，不需要手动生成 id
        final Integer safeBound = (boundFlag == null) ? 0 : (boundFlag != 0 ? 1 : 0);
        final LocalDateTime now = LocalDateTime.now();
        int newBagQty = 1;
        try {
            UserBag existing = userBagMapper.findByUserIdAndItemId(uid, realItemDefId);
            if (existing != null) {
                // 原子 UPDATE：quantity = quantity + 1，解决并发 2 次买时读旧数量丢更新的问题
                int aff = userBagMapper.addQuantity(uid, realItemDefId, 1);
                newBagQty = (existing.getQuantity() == null ? 0 : existing.getQuantity()) + 1;
                if (aff <= 0) {
                    log.warn("purchase uid={} shopRowId={} addQuantity returned 0, existing.quantity={}",
                            uid, shopRowId, existing.getQuantity());
                }
            } else {
                UserBag bagRow = new UserBag();
                // 双保险：手动生成雪花 ID，不依赖 Navicat 是否真的开了 AUTO_INCREMENT（刚才报错证明 Navicat 勾选没实际生效）
                // UserBagMapper.insert 现在 SQL 里显式含 id 列，必须传 id 进来
                long bagId = System.currentTimeMillis() * 10000L + ThreadLocalRandom.current().nextInt(10000);
                bagRow.setId(bagId);
                bagRow.setUserId(uid);
                bagRow.setItemId(realItemDefId);
                bagRow.setQuantity(1);
                // 兜底：is_bound 列 NOT NULL + INSERT 列清单已包含它 → 必须传非 null（DEFAULT 0 不会触发）
                bagRow.setIsBound(safeBound);
                // 兜底：obtained_time 显式设置（V1 NULL DEFAULT CURRENT_TIMESTAMP 也无所谓，显式传最稳）
                bagRow.setObtainedTime(now);
                userBagMapper.insert(bagRow);
                newBagQty = 1;
            }
            // ✅ 写背包 MySQL 成功 → Cache Aside 写后双删：立刻清 Redis 背包缓存 + MQ 异步删兜底
            // 下次 BagService.getUserBag() 查不到缓存 → 从 MySQL 拿最新数据重新回填 → 用户切背包页立刻看到新买的物品
            invalidateUserBagCache(uid);
        } catch (Exception bagEx) {
            // 【关键 Saga 补偿】先立刻退金币（跨服务，bag-service @Transactional 回滚不到 auth-service）
            // 顺序：1.退金币 2.回滚 Redis 库存 3.清背包缓存（防止并发写了脏缓存）4.标记本地事务回滚 5.返回 JSON
            // → 保证"扣了金币没写背包就绝对不能让用户亏"
            log.error("purchase uid={} shopRowId={} realPrice={} 背包写入失败，开始 Saga 补偿：退回金币 realPrice={}",
                    uid, shopRowId, realPrice, realPrice, bagEx);
            Map<String, Object> refundResp = null;
            try {
                refundResp = authInternalClient.refundGold(uid, realPrice);
            } catch (Exception re) {
                log.error("【CRITICAL 资金异常】uid={} 背包写入失败后退回金币也失败！用户亏了 {} 金币！",
                        uid, realPrice, re);
            }
            Integer refundedBalance = null;
            if (refundResp != null && Boolean.TRUE.equals(refundResp.get("ok") == Boolean.TRUE)) {
                Object nb = refundResp.get("new_balance");
                if (nb != null) refundedBalance = Integer.parseInt(nb.toString());
                log.info("purchase uid={} Saga 补偿退金币成功，退了 {} 金币，退完余额 {}",
                        uid, realPrice, refundedBalance);
            }
            rollbackRedisStock(shopRowId);
            // ✅ 兜底清缓存：本地事务会 setRollbackOnly → user_bag MySQL 回滚没变，但有可能并发线程刚写了老缓存，删了更稳
            invalidateUserBagCache(uid);
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();

            int curGold = refundedBalance != null ? refundedBalance : authInternalClient.getGold(uid);
            resp.put("code", 7);
            if (refundedBalance == null) {
                resp.put("message", "背包写入失败，请稍后再试（退金币失败，已记录，请联系客服）");
            } else {
                resp.put("message", "背包写入失败，请稍后再试（已自动退回金币）");
            }
            resp.put("gold_balance", curGold);
            resp.put("bag_quantity", 0);
            return resp;
        }

        // 6. 写订单（先 INIT 马上改 PAID，方便以后加支付流程；同时存真实价格，方便对账）
        long orderId = System.currentTimeMillis() * 1000 + (int)(Math.random() * 1000);
        GoldShopOrderEntity order = new GoldShopOrderEntity();
        order.setId(orderId);
        order.setUserId(uid);
        order.setItemId(realItemDefId);
        order.setPrice(realPrice);
        order.setStatus("INIT");
        goldShopItemMapper.insert(order);
        goldShopItemMapper.updateOrderStatus(orderId, "PAID");

        // 7. 发 MQ（异步扣 MySQL gold_shop_items 表的 quantity，和现在一致；失败不影响当前购买结果，库存对账走定时兜底）
        try {
            messageService.sendPurchaseMessage(uid, shopRowId);
        } catch (Exception e) {
            // log.warn("发送扣库存MQ失败，orderId={}", orderId, e);
            // 不抛错：Redis 库存已扣，购买成功；MySQL 库存少扣 1，后续人工/定时对账
        }

        // 8. 扣完的金币余额从 deductResp 已经读到 newGold（不用再读一次了）
        if (newGold < 0) newGold = 0;

        resp.put("code", 0);
        resp.put("success", true);
        resp.put("message", "购买成功！获得【" + itemName + "】× 1");
        resp.put("gold_balance", newGold);            // 前端 authStore.gold 赋值
        resp.put("item_name", itemName);               // 前端 toast 可选
        resp.put("item_def_id", realItemDefId);        // 方便前端直接跳背包定位
        resp.put("bag_quantity", newBagQty);           // 背包里这个道具的最新数量
        return resp;
    }
}
