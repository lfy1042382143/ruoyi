package com.ruoyi.ai.service.impl;

import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.ai.constant.AiConstants;
import com.ruoyi.ai.constant.AiPromptRole;
import com.ruoyi.ai.domain.AiConversation;
import com.ruoyi.ai.domain.AiMessage;
import com.ruoyi.ai.mapper.AiConversationMapper;
import com.ruoyi.ai.mapper.AiMessageMapper;
import com.ruoyi.ai.service.IAiConversationService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;

/**
 * AI 会话服务实现
 *
 * @author ruoyi-ai
 */
@Service
public class AiConversationServiceImpl implements IAiConversationService
{
    @Autowired
    private AiConversationMapper conversationMapper;

    @Autowired
    private AiMessageMapper messageMapper;

    @Override
    public List<AiConversation> listConversations(Long userId)
    {
        List<AiConversation> list = conversationMapper.selectConversationsByUserId(userId);
        return list == null ? Collections.emptyList() : list;
    }

    @Override
    public AiConversation getOwnConversation(Long conversationId, Long userId)
    {
        if (conversationId == null)
        {
            return null;
        }
        AiConversation conversation = conversationMapper.selectConversationById(conversationId);
        if (conversation != null && !userId.equals(conversation.getUserId()))
        {
            throw new ServiceException("无权访问该会话");
        }
        return conversation;
    }

    @Override
    public AiConversation createConversation(Long userId, String title, String roleCode, String username)
    {
        AiConversation conversation = new AiConversation();
        conversation.setUserId(userId);
        conversation.setTitle(StringUtils.isEmpty(title) ? "新对话" : StringUtils.substring(title, 0, 200));
        conversation.setRoleCode(AiPromptRole.of(roleCode).getCode());
        conversation.setCreateBy(username);
        conversation.setUpdateBy(username);
        conversation.setCreateTime(DateUtils.getNowDate());
        conversation.setUpdateTime(DateUtils.getNowDate());
        conversationMapper.insertConversation(conversation);
        return conversation;
    }

    @Override
    public int updateConversation(AiConversation conversation)
    {
        return conversationMapper.updateConversation(conversation);
    }

    @Override
    public int deleteConversations(Long[] ids, Long userId)
    {
        if (ids == null || ids.length == 0)
        {
            return 0;
        }
        int rows = conversationMapper.deleteConversationByIds(ids, userId);
        if (rows > 0)
        {
            messageMapper.deleteMessagesByConversationIds(ids);
        }
        return rows;
    }

    @Override
    public int clearMessages(Long conversationId, Long userId)
    {
        AiConversation conversation = getOwnConversation(conversationId, userId);
        if (conversation == null)
        {
            throw new ServiceException("会话不存在");
        }
        int rows = messageMapper.deleteMessagesByConversationIds(new Long[] { conversationId });
        AiConversation update = new AiConversation();
        update.setConversationId(conversationId);
        update.setUserId(userId);
        update.setMessageCount(0);
        conversationMapper.updateConversation(update);
        return rows;
    }

    @Override
    public List<AiMessage> listMessages(Long conversationId, Long userId, int limit)
    {
        AiConversation conversation = getOwnConversation(conversationId, userId);
        if (conversation == null)
        {
            throw new ServiceException("会话不存在");
        }
        return messageMapper.selectMessagesByConversationId(conversationId, Math.max(1, limit));
    }

    @Override
    public AiMessage saveMessage(Long conversationId, String role, String content, Long latencyMs)
    {
        AiMessage message = new AiMessage();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content);
        message.setLatencyMs(latencyMs);
        message.setCreateTime(DateUtils.getNowDate());
        messageMapper.insertMessage(message);
        return message;
    }

    @Override
    public void increaseMessageCount(Long conversationId, int delta)
    {
        conversationMapper.updateMessageCount(conversationId, delta);
    }

    /** 校验消息角色是否合法 */
    public static boolean isValidRole(String role)
    {
        return AiConstants.ROLE_USER.equals(role) || AiConstants.ROLE_ASSISTANT.equals(role);
    }
}
