package com.devos.common;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 单机滑动窗口限流（Redis 不可用时的降级实现）：按 用户 + 桶 维度计数，超限抛 42901。
 */
@Component
public class RateLimitService {

    private final ConcurrentHashMap<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public void check(Long userId, String bucket, int limit, long windowMillis) {
        String key = userId + ":" + bucket;
        Deque<Long> deque = windows.computeIfAbsent(key, k -> new ArrayDeque<>());
        long now = System.currentTimeMillis();
        synchronized (deque) {
            while (!deque.isEmpty() && now - deque.peekFirst() >= windowMillis) {
                deque.pollFirst();
            }
            if (deque.size() >= limit) {
                throw new BizException(ErrorCode.TOO_MANY_REQUESTS, "请求过于频繁，请稍后再试");
            }
            deque.addLast(now);
        }
    }
}
