package com.ruoyi.ai.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.ai.domain.AiMessage;

/**
 * AI 消息 Mapper
 *
 * @author ruoyi-ai
 */
public interface AiMessageMapper
{
    List<AiMessage> selectMessagesByConversationId(@Param("conversationId") Long conversationId, @Param("limit") int limit);

    int insertMessage(AiMessage message);

    int deleteMessagesByConversationIds(Long[] conversationIds);
}
