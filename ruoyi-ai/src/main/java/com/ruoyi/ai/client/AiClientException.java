package com.ruoyi.ai.client;

/**
 * AI 模型调用异常
 *
 * @author ruoyi-ai
 */
public class AiClientException extends RuntimeException
{
    private static final long serialVersionUID = 1L;

    public AiClientException(String message)
    {
        super(message);
    }

    public AiClientException(String message, Throwable cause)
    {
        super(message, cause);
    }
}
