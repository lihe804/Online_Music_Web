package com.soundemotion.service.impl;

import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import com.soundemotion.service.RateLimitService;

/**
 * 内存固定窗口限流计数器服务。
 *
 * <p>算法：每个限流键（如 auth:127.0.0.1）维护一个（窗口起始时间戳，窗口内已请求次数）计数器。
 * 在当前时间距窗口起点超过 windowSeconds 秒时自动重置为新窗口并计为第 1 次。
 * 并发安全依赖 {@link ConcurrentHashMap#compute} 的原子性，无需全局加锁。</p>
 *
 * <p>适用边界：单机内存限流（个人作品集网站单实例部署完全够用）；若未来做分布式多实例集群，可改为 Redis 令牌桶。</p>
 */
@Service
public class RateLimitServiceImpl implements RateLimitService {

    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();

    /**
     * 尝试申请一次配额。
     *
     * @param key          限流维度键（包含业务前缀与 IP 或用户 ID）
     * @param limit        一个窗口内允许的最大请求次数（<=0 表示不限流）
     * @param windowSeconds 限流窗口长度（秒）
     * @return 限流判定结果（是否放行 + 若拒绝建议等待的秒数）
     */
    @Override
    public RateCheck check(String key, int limit, long windowSeconds) {
        if (limit <= 0) {
            return new RateCheck(true, 0);
        }
        long now = System.currentTimeMillis();
        long windowMs = windowSeconds * 1000L;
        long[] retryAfter = {0L};

        counters.compute(key, (k, existing) -> {
            if (existing == null || now - existing.startedAtMs >= windowMs) {
                return new Counter(now, 1);
            }
            if (existing.count < limit) {
                return new Counter(existing.startedAtMs, existing.count + 1);
            }
            // 已达上限：计算距离当前窗口结束还剩多少秒（向上取整，最小 1 秒），不递增计数
            retryAfter[0] = Math.max(1L, (windowMs - (now - existing.startedAtMs) + 999L) / 1000L);
            return existing;
        });

        // 内存防泄漏保护：当键数量超过 5000 个（例如遭遇伪造大量源 IP 扫描）时，顺手清理超过两个窗口未活动的过期键
        if (counters.size() > 5000) {
            counters.entrySet().removeIf(entry -> now - entry.getValue().startedAtMs >= windowMs * 2);
        }
        return new RateCheck(retryAfter[0] == 0L, retryAfter[0]);
    }

    /**
     * 限流检查返回值。
     *
     * @param allowed          是否允许本次请求通过
     * @param retryAfterSeconds 拒绝时建议客户端重试等待秒数（通过时为 0）
     */

    /** 内部计数器快照（不可变 record，每次更新生成新实例替换，避免并发修改冲突）。 */
    private record Counter(long startedAtMs, int count) {
    }
}
