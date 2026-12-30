package com.ruoyi.ai;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.ruoyi.ai.client.AiClientException;
import com.ruoyi.ai.client.OpenAiCompatibleClient;
import com.ruoyi.ai.config.AiProperties;
import com.ruoyi.ai.domain.dto.ChatMessage;
import static org.junit.jupiter.api.Assertions.*;

/**
 * OpenAI 兼容客户端单元测试（内置本地 HTTP 模拟服务，无需外部网络）
 *
 * @author ruoyi-ai
 */
class OpenAiCompatibleClientTest
{
    private HttpServer server;
    private OpenAiCompatibleClient client;

    @BeforeEach
    void setUp() throws Exception
    {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        AiProperties properties = new AiProperties();
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/v1");
        properties.setApiKey("test-key");
        properties.setReadTimeout(10);
        client = new OpenAiCompatibleClient(properties, HttpClient.newHttpClient());
    }

    @AfterEach
    void tearDown()
    {
        if (server != null)
        {
            server.stop(0);
        }
    }

    @Test
    void testStreamParsesDeltaEvents()
    {
        server.createContext("/v1/chat/completions", exchange ->
        {
            String body = "data: {\"choices\":[{\"delta\":{\"content\":\"你好\"}}]}\n\n" +
                    "data: {\"choices\":[{\"delta\":{\"content\":\"，若依！\"}}]}\n\n" +
                    "data: [DONE]\n\n";
            exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, 0);
            try (OutputStream out = exchange.getResponseBody())
            {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
        });
        List<String> deltas = new ArrayList<>();
        client.stream(List.of(new ChatMessage("user", "hi")), "test-model", deltas::add);
        assertEquals(List.of("你好", "，若依！"), deltas);
    }

    @Test
    void testCompleteParsesJsonResponse()
    {
        server.createContext("/v1/chat/completions", exchange ->
        {
            String body = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"就绪\"}}]," +
                    "\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":2,\"total_tokens\":12}}";
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = exchange.getResponseBody())
            {
                out.write(bytes);
            }
        });
        OpenAiCompatibleClient.Completion completion = client.complete(List.of(new ChatMessage("user", "hi")), "test-model");
        assertEquals("就绪", completion.getContent());
        assertEquals(12, completion.getTotalTokens());
    }

    @Test
    void testServerErrorThrowsClientException()
    {
        server.createContext("/v1/chat/completions", exchange ->
        {
            byte[] bytes = "{\"error\":{\"message\":\"Invalid API key\"}}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(401, bytes.length);
            try (OutputStream out = exchange.getResponseBody())
            {
                out.write(bytes);
            }
        });
        AiClientException ex = assertThrows(AiClientException.class,
                () -> client.complete(List.of(new ChatMessage("user", "hi")), "test-model"));
        assertTrue(ex.getMessage().contains("Invalid API key"));
    }
}
