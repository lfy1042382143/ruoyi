package com.ruoyi.ai.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * AI 对话请求
 *
 * @author ruoyi-ai
 */
public class ChatRequest
{
    /** 会话ID，为空时自动创建新会话 */
    private Long conversationId;

    /** 用户输入内容 */
    @NotBlank(message = "对话内容不能为空")
    @Size(max = 4000, message = "单次输入不能超过4000个字符")
    private String content;

    /** 提示词角色编码，默认 general */
    private String roleCode;

    /** 是否流式输出，默认 true */
    private boolean stream = true;

    public Long getConversationId()
    {
        return conversationId;
    }

    public void setConversationId(Long conversationId)
    {
        this.conversationId = conversationId;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public String getRoleCode()
    {
        return roleCode;
    }

    public void setRoleCode(String roleCode)
    {
        this.roleCode = roleCode;
    }

    public boolean isStream()
    {
        return stream;
    }

    public void setStream(boolean stream)
    {
        this.stream = stream;
    }
}
