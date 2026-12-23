package com.devos.module.account.service;

import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败计数（单机内存版，Redis 为可选依赖）：连续 5 次失败锁定 60 秒。
 */
@Service
public class LoginAttemptService {

    private static final int MAX_FAILURES = 5;
    private static final long LOCK_MILLIS = 60_000L;

    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    public void checkLocked(String account) {
        Attempt attempt = attempts.get(account);
        if (attempt == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (attempt.lockedUntil > now) {
            long seconds = (attempt.lockedUntil - now) / 1000 + 1;
            throw new BizException(ErrorCode.TOO_MANY_REQUESTS, "登录失败次数过多，请 " + seconds + " 秒后再试");
        }
        if (attempt.lockedUntil > 0) {
            attempts.remove(account);
        }
    }

    public void recordFailure(String account) {
        Attempt attempt = attempts.computeIfAbsent(account, k -> new Attempt());
        synchronized (attempt) {
            attempt.failures++;
            if (attempt.failures >= MAX_FAILURES) {
                attempt.failures = 0;
                attempt.lockedUntil = System.currentTimeMillis() + LOCK_MILLIS;
            }
        }
    }

    public void reset(String account) {
        attempts.remove(account);
    }

    private static final class Attempt {
        private int failures;
        private long lockedUntil;
    }
}
