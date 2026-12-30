package com.ruoyi.ai.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.ai.config.AiProperties;
import com.ruoyi.ai.domain.dto.ChatMessage;
import com.ruoyi.common.utils.StringUtils;

/**
 * OpenAI Chat Completions 兼容客户端
 * <p>
 * 基于 JDK 17 原生 HttpClient 实现，无需引入额外 SDK，可对接 OpenAI、
 * DeepSeek、通义千问、 moonshot、Ollama 等任意兼容 /v1/chat/completions 的服务。
 *
 * @author ruoyi-ai
 */
public class OpenAiCompatibleClient
{
    private final AiProperties properties;
    private final HttpClient httpClient;

    public OpenAiCompatibleClient(AiProperties properties, HttpClient httpClient)
    {
        this.properties = properties;
        this.httpClient = httpClient;
    }

    /**
     * 非流式对话补全
     */
    public Completion complete(List<ChatMessage> messages, String model)
    {
        String requestBody = buildBody(messages, model, false);
        HttpRequest request = buildRequest(requestBody, false);
        try
        {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300)
            {
                throw new AiClientException("AI 服务返回错误（HTTP " + response.statusCode() + "）：" + extractError(response.body()));
            }
            JSONObject json = JSON.parseObject(response.body());
            JSONArray choices = json == null ? null : json.getJSONArray("choices");
            if (choices == null || choices.isEmpty())
            {
                throw new AiClientException("AI 服务未返回有效结果：" + extractError(response.body()));
            }
            String content = choices.getJSONObject(0).getJSONObject("message").getString("content");
            Completion completion = new Completion(content == null ? "" : content);
            JSONObject usage = json.getJSONObject("usage");
            if (usage != null)
            {
                completion.setPromptTokens(usage.getIntValue("prompt_tokens"));
                completion.setCompletionTokens(usage.getIntValue("completion_tokens"));
                completion.setTotalTokens(usage.getIntValue("total_tokens"));
            }
            return completion;
        }
        catch (IOException e)
        {
            throw new AiClientException("连接 AI 服务失败：" + e.getMessage(), e);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new AiClientException("AI 请求被中断", e);
        }
    }

    /**
     * 流式对话补全，逐段回调增量文本
     */
    public void stream(List<ChatMessage> messages, String model, Consumer<String> onDelta)
    {
        String requestBody = buildBody(messages, model, true);
        HttpRequest request = buildRequest(requestBody, true);
        try
        {
            HttpResponse<Stream<String>> response = httpClient.send(request, HttpResponse.BodyHandlers.ofLines());
            if (response.statusCode() < 200 || response.statusCode() >= 300)
            {
                String errorBody;
                try (Stream<String> lines = response.body())
                {
                    errorBody = lines.collect(Collectors.joining("\n"));
                }
                throw new AiClientException("AI 服务返回错误（HTTP " + response.statusCode() + "）：" + extractError(errorBody));
            }
            try (Stream<String> lines = response.body())
            {
                lines.forEach(line -> consumeSseLine(line, onDelta));
            }
        }
        catch (IOException e)
        {
            throw new AiClientException("连接 AI 服务失败：" + e.getMessage(), e);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new AiClientException("AI 请求被中断", e);
        }
    }

    /** 解析单行 SSE data 事件（package-private 便于单元测试） */
    static void consumeSseLine(String line, Consumer<String> onDelta)
    {
        if (line == null || !line.startsWith("data:"))
        {
            return;
        }
        String data = line.substring(5).trim();
        if (StringUtils.isEmpty(data) || "[DONE]".equalsIgnoreCase(data))
        {
            return;
        }
        JSONObject json = JSON.parseObject(data);
        if (json == null)
        {
            return;
        }
        if (json.containsKey("error"))
        {
            throw new AiClientException(extractError(data));
        }
        JSONArray choices = json.getJSONArray("choices");
        if (choices == null || choices.isEmpty())
        {
            return;
        }
        JSONObject first = choices.getJSONObject(0);
        JSONObject delta = first.getJSONObject("delta");
        if (delta != null)
        {
            String content = delta.getString("content");
            if (StringUtils.isNotEmpty(content))
            {
                onDelta.accept(content);
            }
        }
    }

    private String buildBody(List<ChatMessage> messages, String model, boolean stream)
    {
        JSONObject body = new JSONObject();
        body.put("model", StringUtils.isEmpty(model) ? properties.getModel() : model);
        body.put("messages", messages);
        body.put("stream", stream);
        if (properties.getTemperature() != null)
        {
            body.put("temperature", properties.getTemperature());
        }
        if (properties.getMaxTokens() != null && properties.getMaxTokens() > 0)
        {
            body.put("max_tokens", properties.getMaxTokens());
        }
        return body.toJSONString();
    }

    private HttpRequest buildRequest(String body, boolean stream)
    {
        String baseUrl = StringUtils.isEmpty(properties.getBaseUrl()) ? "https://api.openai.com/v1" : properties.getBaseUrl();
        String url = baseUrl.replaceAll("/+$", "") + "/chat/completions";
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(Math.max(5, properties.getReadTimeout())))
                .header("Content-Type", "application/json; charset=utf-8")
                .header("Accept", stream ? "text/event-stream" : "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        if (StringUtils.isNotEmpty(properties.getApiKey()))
        {
            builder.header("Authorization", "Bearer " + properties.getApiKey().trim());
        }
        return builder.build();
    }

    private static String extractError(String body)
    {
        if (StringUtils.isEmpty(body))
        {
            return "未知错误";
        }
        try
        {
            JSONObject json = JSON.parseObject(body);
            if (json != null)
            {
                JSONObject error = json.getJSONObject("error");
                if (error != null)
                {
                    return error.getString("message", body);
                }
                if (json.containsKey("message"))
                {
                    return json.getString("message");
                }
            }
        }
        catch (Exception ignored)
        {
            // 返回原始响应文本
        }
        return body.length() > 500 ? body.substring(0, 500) : body;
    }

    /** 非流式补全结果 */
    public static class Completion
    {
        private final String content;
        private int promptTokens;
        private int completionTokens;
        private int totalTokens;

        public Completion(String content)
        {
            this.content = content;
        }

        public String getContent()
        {
            return content;
        }

        public int getPromptTokens()
        {
            return promptTokens;
        }

        public void setPromptTokens(int promptTokens)
        {
            this.promptTokens = promptTokens;
        }

        public int getCompletionTokens()
        {
            return completionTokens;
        }

        public void setCompletionTokens(int completionTokens)
        {
            this.completionTokens = completionTokens;
        }

        public int getTotalTokens()
        {
            return totalTokens;
        }

        public void setTotalTokens(int totalTokens)
        {
            this.totalTokens = totalTokens;
        }
    }
}
