package com.ruoyi.ai.domain.vo;

import java.util.List;

/**
 * AI 前端可用配置视图（不含敏感信息）
 *
 * @author ruoyi-ai
 */
public class AiConfigVo
{
    private boolean enabled;
    private boolean apiKeyConfigured;
    private String baseUrl;
    private String model;
    private Integer maxTokens;
    private int rateLimitPerMinute;
    private List<PromptRoleVo> roles;

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public boolean isApiKeyConfigured()
    {
        return apiKeyConfigured;
    }

    public void setApiKeyConfigured(boolean apiKeyConfigured)
    {
        this.apiKeyConfigured = apiKeyConfigured;
    }

    public String getBaseUrl()
    {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl)
    {
        this.baseUrl = baseUrl;
    }

    public String getModel()
    {
        return model;
    }

    public void setModel(String model)
    {
        this.model = model;
    }

    public Integer getMaxTokens()
    {
        return maxTokens;
    }

    public void setMaxTokens(Integer maxTokens)
    {
        this.maxTokens = maxTokens;
    }

    public int getRateLimitPerMinute()
    {
        return rateLimitPerMinute;
    }

    public void setRateLimitPerMinute(int rateLimitPerMinute)
    {
        this.rateLimitPerMinute = rateLimitPerMinute;
    }

    public List<PromptRoleVo> getRoles()
    {
        return roles;
    }

    public void setRoles(List<PromptRoleVo> roles)
    {
        this.roles = roles;
    }
}
