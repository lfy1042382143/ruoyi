package com.ruoyi.ai.domain.vo;

/**
 * SSE 流式响应事件
 *
 * @author ruoyi-ai
 */
public class StreamEventVo
{
    /** delta / done / error */
    private String type;

    /** 增量文本内容 */
    private String content;

    /** 会话ID */
    private Long conversationId;

    /** 助手消息ID */
    private Long messageId;

    /** 总耗时（毫秒） */
    private long latencyMs;

    /** 错误说明 */
    private String message;

    public String getType()
    {
        return type;
    }

    public void setType(String type)
    {
        this.type = type;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public Long getConversationId()
    {
        return conversationId;
    }

    public void setConversationId(Long conversationId)
    {
        this.conversationId = conversationId;
    }

    public Long getMessageId()
    {
        return messageId;
    }

    public void setMessageId(Long messageId)
    {
        this.messageId = messageId;
    }

    public long getLatencyMs()
    {
        return latencyMs;
    }

    public void setLatencyMs(long latencyMs)
    {
        this.latencyMs = latencyMs;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }
}
