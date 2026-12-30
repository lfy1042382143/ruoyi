package com.ruoyi.ai.service;

import java.util.List;
import java.util.function.Consumer;
import com.ruoyi.ai.domain.AiChatLog;
import com.ruoyi.ai.domain.AiConversation;
import com.ruoyi.ai.domain.dto.ChatMessage;
import com.ruoyi.ai.domain.dto.ChatRequest;
import com.ruoyi.ai.domain.vo.AiConfigVo;
import com.ruoyi.ai.domain.vo.StreamEventVo;

/**
 * AI 对话服务接口
 *
 * @author ruoyi-ai
 */
public interface IAiChatService
{
    /** 获取前端可见配置（不含密钥） */
    AiConfigVo getConfig();

    /** 校验请求、准备会话上下文并保存用户输入 */
    ChatSession startChat(ChatRequest request, Long userId, String username);

    /** 非流式补全并持久化助手回复 */
    SyncResult complete(ChatSession session);

    /** 流式补全并持久化助手回复 */
    void stream(ChatSession session, Consumer<StreamEventVo> emitter);

    /** 非流式对话（startChat + complete 的组合） */
    SyncResult chatSync(ChatRequest request, Long userId, String username);

    /** 流式对话（startChat + stream 的组合） */
    void chatStream(ChatRequest request, Long userId, String username, Consumer<StreamEventVo> emitter);

    /** 查询调用日志 */
    List<AiChatLog> listLogs(AiChatLog query);

    /** 删除调用日志 */
    int deleteLogs(Long[] ids);

    /** 一次对话的上下文（已完成校验并保存用户消息） */
    class ChatSession
    {
        private AiConversation conversation;
        private List<ChatMessage> messages;
        private String roleCode;
        private String prompt;
        private Long userId;
        private String username;

        public AiConversation getConversation()
        {
            return conversation;
        }

        public void setConversation(AiConversation conversation)
        {
            this.conversation = conversation;
        }

        public List<ChatMessage> getMessages()
        {
            return messages;
        }

        public void setMessages(List<ChatMessage> messages)
        {
            this.messages = messages;
        }

        public String getRoleCode()
        {
            return roleCode;
        }

        public void setRoleCode(String roleCode)
        {
            this.roleCode = roleCode;
        }

        public String getPrompt()
        {
            return prompt;
        }

        public void setPrompt(String prompt)
        {
            this.prompt = prompt;
        }

        public Long getUserId()
        {
            return userId;
        }

        public void setUserId(Long userId)
        {
            this.userId = userId;
        }

        public String getUsername()
        {
            return username;
        }

        public void setUsername(String username)
        {
            this.username = username;
        }
    }

    /** 非流式对话结果 */
    class SyncResult
    {
        private Long conversationId;
        private Long messageId;
        private String content;
        private long latencyMs;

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

        public String getContent()
        {
            return content;
        }

        public void setContent(String content)
        {
            this.content = content;
        }

        public long getLatencyMs()
        {
            return latencyMs;
        }

        public void setLatencyMs(long latencyMs)
        {
            this.latencyMs = latencyMs;
        }
    }
}
