package com.ruoyi.ai.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.ruoyi.ai.client.OpenAiCompatibleClient;

/**
 * AI 模块装配配置
 *
 * @author ruoyi-ai
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig
{
    @Bean
    public HttpClient aiHttpClient(AiProperties properties)
    {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.max(1, properties.getConnectTimeout())))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Bean
    public OpenAiCompatibleClient openAiCompatibleClient(AiProperties properties, HttpClient aiHttpClient)
    {
        return new OpenAiCompatibleClient(properties, aiHttpClient);
    }
}
