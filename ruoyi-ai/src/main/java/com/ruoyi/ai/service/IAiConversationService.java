package com.ruoyi.ai.service;

import java.util.List;
import com.ruoyi.ai.domain.AiConversation;
import com.ruoyi.ai.domain.AiMessage;

/**
 * AI 会话服务接口
 *
 * @author ruoyi-ai
 */
public interface IAiConversationService
{
    List<AiConversation> listConversations(Long userId);

    AiConversation getOwnConversation(Long conversationId, Long userId);

    AiConversation createConversation(Long userId, String title, String roleCode, String username);

    int updateConversation(AiConversation conversation);

    int deleteConversations(Long[] ids, Long userId);

    int clearMessages(Long conversationId, Long userId);

    List<AiMessage> listMessages(Long conversationId, Long userId, int limit);

    AiMessage saveMessage(Long conversationId, String role, String content, Long latencyMs);

    void increaseMessageCount(Long conversationId, int delta);
}
