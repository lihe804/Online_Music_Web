package com.soundemotion.service;

/**
 * 接口限流服务接口：按时间窗口限制单个限流键（IP 或用户 ID）的请求频率。
 */
public interface RateLimitService {

    /**
     * 尝试为指定限流键申请一次请求配额。
     *
     * @param key          限流维度键
     * @param limit        窗口内允许的最大次数（<=0 表示不限流）
     * @param windowSeconds 窗口长度（秒）
     * @return 限流判定结果（是否允许放行 + 建议重试等待秒数）
     */
    RateCheck check(String key, int limit, long windowSeconds);

    /**
     * 限流检查返回值（定义在接口中便于 Service 实现与 Filter 调用方共享）。
     *
     * @param allowed           是否允许本次请求通过
     * @param retryAfterSeconds 被拒绝时建议等待的秒数（通过时为 0）
     */
    record RateCheck(boolean allowed, long retryAfterSeconds) {
    }
}
