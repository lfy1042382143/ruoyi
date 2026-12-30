package com.ruoyi.ai.mapper;

import java.util.List;
import com.ruoyi.ai.domain.AiChatLog;

/**
 * AI 调用日志 Mapper
 *
 * @author ruoyi-ai
 */
public interface AiChatLogMapper
{
    int insertChatLog(AiChatLog chatLog);

    List<AiChatLog> selectChatLogList(AiChatLog chatLog);

    int deleteChatLogByIds(Long[] ids);
}
