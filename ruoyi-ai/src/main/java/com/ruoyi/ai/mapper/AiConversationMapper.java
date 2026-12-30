package com.ruoyi.ai.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.ai.domain.AiConversation;

/**
 * AI 会话 Mapper
 *
 * @author ruoyi-ai
 */
public interface AiConversationMapper
{
    AiConversation selectConversationById(Long conversationId);

    List<AiConversation> selectConversationsByUserId(Long userId);

    int insertConversation(AiConversation conversation);

    int updateConversation(AiConversation conversation);

    int updateMessageCount(@Param("conversationId") Long conversationId, @Param("delta") int delta);

    int deleteConversationByIds(@Param("ids") Long[] ids, @Param("userId") Long userId);
}
