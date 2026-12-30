package com.ruoyi.ai.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * 基于滑动窗口的单节点请求限流器
 * <p>
 * 用于防止单个用户短时间内高频调用模型造成费用失控；多实例部署时建议替换为 Redis 限流。
 *
 * @author ruoyi-ai
 */
@Component
public class AiRateLimiter
{
    private final Map<Long, Deque<Long>> windows = new ConcurrentHashMap<>();

    /**
     * 尝试获取一次调用配额
     *
     * @param userId  用户ID
     * @param maxPerMinute 每分钟允许次数，<=0 表示不限制
     * @return true 表示允许，false 表示触发限流
     */
    public boolean tryAcquire(Long userId, int maxPerMinute)
    {
        if (maxPerMinute <= 0 || userId == null)
        {
            return true;
        }
        long now = System.currentTimeMillis();
        long windowStart = now - 60_000L;
        Deque<Long> queue = windows.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (queue)
        {
            while (!queue.isEmpty() && queue.peekFirst() < windowStart)
            {
                queue.pollFirst();
            }
            if (queue.size() >= maxPerMinute)
            {
                return false;
            }
            queue.addLast(now);
            if (windows.size() > 1000)
            {
                windows.entrySet().removeIf(entry ->
                {
                    synchronized (entry.getValue())
                    {
                        return entry.getValue().isEmpty() || entry.getValue().peekLast() < windowStart;
                    }
                });
            }
            return true;
        }
    }
}
