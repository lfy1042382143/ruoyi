package com.ruoyi.ai;

import java.util.List;
import org.junit.jupiter.api.Test;
import com.ruoyi.ai.constant.AiPromptRole;
import com.ruoyi.ai.domain.vo.PromptRoleVo;
import com.ruoyi.ai.service.AiRateLimiter;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 角色与限流器单元测试
 *
 * @author ruoyi-ai
 */
class AiCoreTest
{
    @Test
    void testPromptRoles()
    {
        List<PromptRoleVo> roles = AiPromptRole.listVo();
        assertEquals(5, roles.size());
        assertEquals(AiPromptRole.RUOYI, AiPromptRole.of("ruoyi"));
        assertEquals(AiPromptRole.GENERAL, AiPromptRole.of("unknown"));
        assertTrue(AiPromptRole.RUOYI.getSystemPrompt().contains("RuoYi-Vue"));
    }

    @Test
    void testRateLimiter()
    {
        AiRateLimiter limiter = new AiRateLimiter();
        assertTrue(limiter.tryAcquire(1L, 2));
        assertTrue(limiter.tryAcquire(1L, 2));
        assertFalse(limiter.tryAcquire(1L, 2));
        assertTrue(limiter.tryAcquire(2L, 2));
        assertTrue(limiter.tryAcquire(1L, 0));
    }
}
