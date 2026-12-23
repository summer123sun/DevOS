package com.devos.module.account.service;

import com.devos.common.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginAttemptServiceTest {

    @Test
    void lockAfterFiveFailures() {
        LoginAttemptService service = new LoginAttemptService();
        for (int i = 0; i < 5; i++) {
            service.recordFailure("alice");
        }

        BizException ex = assertThrows(BizException.class, () -> service.checkLocked("alice"));
        assertEquals(42901, ex.getCode());

        service.reset("alice");
        assertDoesNotThrow(() -> service.checkLocked("alice"));
    }

    @Test
    void fourFailuresDoNotLock() {
        LoginAttemptService service = new LoginAttemptService();
        for (int i = 0; i < 4; i++) {
            service.recordFailure("bob");
        }

        assertDoesNotThrow(() -> service.checkLocked("bob"));
    }
}
