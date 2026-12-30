package com.ruoyi.ai.domain.dto;

/**
 * OpenAI 协议对话消息
 *
 * @author ruoyi-ai
 */
public class ChatMessage
{
    private String role;
    private String content;

    public ChatMessage()
    {
    }

    public ChatMessage(String role, String content)
    {
        this.role = role;
        this.content = content;
    }

    public String getRole()
    {
        return role;
    }

    public void setRole(String role)
    {
        this.role = role;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }
}
