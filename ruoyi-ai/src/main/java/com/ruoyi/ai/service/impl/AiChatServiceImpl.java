package com.ruoyi.ai.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.ai.client.AiClientException;
import com.ruoyi.ai.client.OpenAiCompatibleClient;
import com.ruoyi.ai.config.AiProperties;
import com.ruoyi.ai.constant.AiConstants;
import com.ruoyi.ai.constant.AiPromptRole;
import com.ruoyi.ai.domain.AiChatLog;
import com.ruoyi.ai.domain.AiConversation;
import com.ruoyi.ai.domain.AiMessage;
import com.ruoyi.ai.domain.dto.ChatMessage;
import com.ruoyi.ai.domain.dto.ChatRequest;
import com.ruoyi.ai.domain.vo.AiConfigVo;
import com.ruoyi.ai.domain.vo.StreamEventVo;
import com.ruoyi.ai.mapper.AiChatLogMapper;
import com.ruoyi.ai.service.AiRateLimiter;
import com.ruoyi.ai.service.IAiChatService;
import com.ruoyi.ai.service.IAiConversationService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;

/**
 * AI 对话服务实现
 *
 * @author ruoyi-ai
 */
@Service
public class AiChatServiceImpl implements IAiChatService
{
    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    @Autowired
    private AiProperties properties;

    @Autowired
    private OpenAiCompatibleClient client;

    @Autowired
    private IAiConversationService conversationService;

    @Autowired
    private AiChatLogMapper chatLogMapper;

    @Autowired
    private AiRateLimiter rateLimiter;

    @Override
    public AiConfigVo getConfig()
    {
        AiConfigVo vo = new AiConfigVo();
        vo.setEnabled(properties.isEnabled());
        vo.setApiKeyConfigured(StringUtils.isNotEmpty(properties.getApiKey()));
        vo.setBaseUrl(properties.getBaseUrl());
        vo.setModel(properties.getModel());
        vo.setMaxTokens(properties.getMaxTokens());
        vo.setRateLimitPerMinute(properties.getRateLimitPerMinute());
        vo.setRoles(AiPromptRole.listVo());
        return vo;
    }

    @Override
    public ChatSession startChat(ChatRequest request, Long userId, String username)
    {
        if (!properties.isEnabled())
        {
            throw new ServiceException("AI 助手功能未启用，请在 application.yml 中开启 ruoyi.ai.enabled");
        }
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (StringUtils.isEmpty(content))
        {
            throw new ServiceException("对话内容不能为空");
        }
        if (content.length() > properties.getMaxInputLength())
        {
            throw new ServiceException("单次输入不能超过 " + properties.getMaxInputLength() + " 个字符");
        }
        if (!rateLimiter.tryAcquire(userId, properties.getRateLimitPerMinute()))
        {
            throw new ServiceException("请求过于频繁，请每分钟不超过 " + properties.getRateLimitPerMinute() + " 次");
        }
        if (StringUtils.isEmpty(properties.getApiKey()) && !isLocalEndpoint(properties.getBaseUrl()))
        {
            throw new ServiceException("尚未配置 AI API Key，请设置环境变量 AI_API_KEY 或修改 ruoyi.ai.api-key");
        }

        AiPromptRole requestedRole = StringUtils.isEmpty(request.getRoleCode()) ? null : AiPromptRole.of(request.getRoleCode());
        AiConversation conversation;
        AiPromptRole role;
        if (request.getConversationId() == null)
        {
            role = requestedRole == null ? AiPromptRole.GENERAL : requestedRole;
            conversation = conversationService.createConversation(userId, buildTitle(content), role.getCode(), username);
        }
        else
        {
            conversation = conversationService.getOwnConversation(request.getConversationId(), userId);
            if (conversation == null)
            {
                throw new ServiceException("会话不存在或已被删除");
            }
            role = requestedRole == null ? AiPromptRole.of(conversation.getRoleCode()) : requestedRole;
            if (requestedRole != null && !role.getCode().equals(conversation.getRoleCode()))
            {
                AiConversation update = new AiConversation();
                update.setConversationId(conversation.getConversationId());
                update.setUserId(userId);
                update.setRoleCode(role.getCode());
                conversationService.updateConversation(update);
                conversation.setRoleCode(role.getCode());
            }
            if ("新对话".equals(conversation.getTitle()))
            {
                AiConversation update = new AiConversation();
                update.setConversationId(conversation.getConversationId());
                update.setUserId(userId);
                update.setTitle(buildTitle(content));
                conversationService.updateConversation(update);
                conversation.setTitle(buildTitle(content));
            }
        }

        List<AiMessage> history = conversationService.listMessages(conversation.getConversationId(), userId,
                Math.max(1, properties.getMaxHistory()));

        String systemPrompt = role == AiPromptRole.GENERAL && StringUtils.isNotEmpty(properties.getSystemPrompt())
                ? properties.getSystemPrompt()
                : role.getSystemPrompt();

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(new ChatMessage(AiConstants.ROLE_SYSTEM, systemPrompt));
        for (AiMessage item : history)
        {
            if (AiConversationServiceImpl.isValidRole(item.getRole()))
            {
                messages.add(new ChatMessage(item.getRole(), item.getContent()));
            }
        }
        messages.add(new ChatMessage(AiConstants.ROLE_USER, content));

        conversationService.saveMessage(conversation.getConversationId(), AiConstants.ROLE_USER, content, null);
        conversationService.increaseMessageCount(conversation.getConversationId(), 1);

        ChatSession session = new ChatSession();
        session.setConversation(conversation);
        session.setMessages(messages);
        session.setRoleCode(role.getCode());
        session.setPrompt(content);
        session.setUserId(userId);
        session.setUsername(username);
        return session;
    }

    @Override
    public SyncResult complete(ChatSession session)
    {
        long start = System.currentTimeMillis();
        try
        {
            OpenAiCompatibleClient.Completion completion = client.complete(session.getMessages(), properties.getModel());
            String content = completion.getContent();
            long latency = System.currentTimeMillis() - start;
            Long conversationId = session.getConversation().getConversationId();
            AiMessage saved = conversationService.saveMessage(conversationId, AiConstants.ROLE_ASSISTANT, content, latency);
            conversationService.increaseMessageCount(conversationId, 1);
            saveLog(session, content, latency, AiConstants.STATUS_SUCCESS, null);

            SyncResult result = new SyncResult();
            result.setConversationId(conversationId);
            result.setMessageId(saved.getMessageId());
            result.setContent(content);
            result.setLatencyMs(latency);
            return result;
        }
        catch (Exception e)
        {
            saveLog(session, null, System.currentTimeMillis() - start, AiConstants.STATUS_FAIL, e.getMessage());
            throw e instanceof AiClientException ? (AiClientException) e : new AiClientException("AI 调用失败：" + e.getMessage(), e);
        }
    }

    @Override
    public void stream(ChatSession session, Consumer<StreamEventVo> emitter)
    {
        long start = System.currentTimeMillis();
        StringBuilder answer = new StringBuilder();
        try
        {
            client.stream(session.getMessages(), properties.getModel(), delta ->
            {
                answer.append(delta);
                StreamEventVo event = new StreamEventVo();
                event.setType(AiConstants.EVENT_DELTA);
                event.setContent(delta);
                emitter.accept(event);
            });
        }
        catch (Exception e)
        {
            long latency = System.currentTimeMillis() - start;
            saveLog(session, answer.toString(), latency, AiConstants.STATUS_FAIL, e.getMessage());
            emitter.accept(errorEvent("AI 调用失败：" + e.getMessage()));
            return;
        }

        long latency = System.currentTimeMillis() - start;
        String content = answer.length() > 0 ? answer.toString() : "（模型未返回内容）";
        Long conversationId = session.getConversation().getConversationId();
        AiMessage saved = conversationService.saveMessage(conversationId, AiConstants.ROLE_ASSISTANT, content, latency);
        conversationService.increaseMessageCount(conversationId, 1);
        saveLog(session, content, latency, AiConstants.STATUS_SUCCESS, null);

        StreamEventVo done = new StreamEventVo();
        done.setType(AiConstants.EVENT_DONE);
        done.setConversationId(conversationId);
        done.setMessageId(saved.getMessageId());
        done.setLatencyMs(latency);
        emitter.accept(done);
    }

    @Override
    public SyncResult chatSync(ChatRequest request, Long userId, String username)
    {
        return complete(startChat(request, userId, username));
    }

    @Override
    public void chatStream(ChatRequest request, Long userId, String username, Consumer<StreamEventVo> emitter)
    {
        stream(startChat(request, userId, username), emitter);
    }

    @Override
    public List<AiChatLog> listLogs(AiChatLog query)
    {
        List<AiChatLog> list = chatLogMapper.selectChatLogList(query);
        return list == null ? Collections.emptyList() : list;
    }

    @Override
    public int deleteLogs(Long[] ids)
    {
        if (ids == null || ids.length == 0)
        {
            return 0;
        }
        return chatLogMapper.deleteChatLogByIds(ids);
    }

    private String buildTitle(String content)
    {
        String title = content.replaceAll("\\s+", " ");
        return title.length() > 30 ? title.substring(0, 30) + "..." : title;
    }

    private void saveLog(ChatSession session, String completion, long latencyMs, String status, String errorMsg)
    {
        try
        {
            AiChatLog chatLog = new AiChatLog();
            chatLog.setConversationId(session.getConversation().getConversationId());
            chatLog.setUserId(session.getUserId());
            chatLog.setUserName(session.getUsername());
            chatLog.setRoleCode(session.getRoleCode());
            chatLog.setModel(properties.getModel());
            chatLog.setPrompt(StringUtils.substring(session.getPrompt(), 0, 2000));
            chatLog.setCompletion(completion == null ? null : StringUtils.substring(completion, 0, 4000));
            chatLog.setLatencyMs(latencyMs);
            chatLog.setStatus(status);
            chatLog.setErrorMsg(errorMsg == null ? null : StringUtils.substring(errorMsg, 0, 500));
            chatLog.setCreateBy(session.getUsername());
            chatLogMapper.insertChatLog(chatLog);
        }
        catch (Exception e)
        {
            log.error("写入 AI 调用日志失败", e);
        }
    }

    private StreamEventVo errorEvent(String message)
    {
        StreamEventVo event = new StreamEventVo();
        event.setType(AiConstants.EVENT_ERROR);
        event.setMessage(message);
        return event;
    }

    private boolean isLocalEndpoint(String baseUrl)
    {
        if (StringUtils.isEmpty(baseUrl))
        {
            return false;
        }
        String url = baseUrl.toLowerCase();
        return url.contains("localhost") || url.contains("127.0.0.1") || url.contains("[::1]");
    }
}
