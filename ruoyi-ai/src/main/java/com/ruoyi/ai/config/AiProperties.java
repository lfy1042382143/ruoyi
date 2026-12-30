package com.ruoyi.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 助手配置属性
 * <p>
 * 对应 application.yml 中的 {@code ruoyi.ai} 节点，所有兼容 OpenAI Chat Completions
 * 协议的服务均可通过修改 base-url / api-key / model 直接接入。
 *
 * @author ruoyi-ai
 */
@ConfigurationProperties(prefix = "ruoyi.ai")
public class AiProperties
{
    /** 是否启用 AI 模块 */
    private boolean enabled = true;

    /** OpenAI 兼容 API 基础地址（不含 /chat/completions） */
    private String baseUrl = "https://api.openai.com/v1";

    /** API 密钥，建议通过环境变量注入 */
    private String apiKey = "";

    /** 默认模型 */
    private String model = "gpt-4o-mini";

    /** 默认系统提示词 */
    private String systemPrompt = "你是若依管理系统内置的智能助手，回答简洁、准确。";

    /** 采样温度 */
    private Double temperature = 0.7;

    /** 最大输出 token */
    private Integer maxTokens = 2048;

    /** 上下文最大历史消息条数 */
    private int maxHistory = 20;

    /** 单次输入最大字符数 */
    private int maxInputLength = 4000;

    /** 连接超时（秒） */
    private int connectTimeout = 10;

    /** 读取超时（秒） */
    private int readTimeout = 120;

    /** 单用户每分钟最大请求数，0 表示不限制 */
    private int rateLimitPerMinute = 20;

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public String getBaseUrl()
    {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl)
    {
        this.baseUrl = baseUrl;
    }

    public String getApiKey()
    {
        return apiKey;
    }

    public void setApiKey(String apiKey)
    {
        this.apiKey = apiKey;
    }

    public String getModel()
    {
        return model;
    }

    public void setModel(String model)
    {
        this.model = model;
    }

    public String getSystemPrompt()
    {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt)
    {
        this.systemPrompt = systemPrompt;
    }

    public Double getTemperature()
    {
        return temperature;
    }

    public void setTemperature(Double temperature)
    {
        this.temperature = temperature;
    }

    public Integer getMaxTokens()
    {
        return maxTokens;
    }

    public void setMaxTokens(Integer maxTokens)
    {
        this.maxTokens = maxTokens;
    }

    public int getMaxHistory()
    {
        return maxHistory;
    }

    public void setMaxHistory(int maxHistory)
    {
        this.maxHistory = maxHistory;
    }

    public int getMaxInputLength()
    {
        return maxInputLength;
    }

    public void setMaxInputLength(int maxInputLength)
    {
        this.maxInputLength = maxInputLength;
    }

    public int getConnectTimeout()
    {
        return connectTimeout;
    }

    public void setConnectTimeout(int connectTimeout)
    {
        this.connectTimeout = connectTimeout;
    }

    public int getReadTimeout()
    {
        return readTimeout;
    }

    public void setReadTimeout(int readTimeout)
    {
        this.readTimeout = readTimeout;
    }

    public int getRateLimitPerMinute()
    {
        return rateLimitPerMinute;
    }

    public void setRateLimitPerMinute(int rateLimitPerMinute)
    {
        this.rateLimitPerMinute = rateLimitPerMinute;
    }
}
