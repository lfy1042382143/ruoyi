package com.ruoyi.ai.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.ai.constant.AiPromptRole;
import com.ruoyi.ai.domain.AiChatLog;
import com.ruoyi.ai.domain.AiConversation;
import com.ruoyi.ai.domain.dto.ChatRequest;
import com.ruoyi.ai.domain.vo.StreamEventVo;
import com.ruoyi.ai.service.IAiChatService;
import com.ruoyi.ai.service.IAiConversationService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;

/**
 * AI 智能助手接口
 *
 * @author ruoyi-ai
 */
@RestController
@RequestMapping("/ai/chat")
public class AiChatController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(AiChatController.class);

    private final IAiChatService aiChatService;
    private final IAiConversationService conversationService;

    public AiChatController(IAiChatService aiChatService, IAiConversationService conversationService)
    {
        this.aiChatService = aiChatService;
        this.conversationService = conversationService;
    }

    /** 获取前端可用配置与角色列表 */
    @GetMapping("/config")
    public AjaxResult config()
    {
        return success(aiChatService.getConfig());
    }

    /** 获取内置提示词角色 */
    @GetMapping("/roles")
    public AjaxResult roles()
    {
        return success(AiPromptRole.listVo());
    }

    /** 查询当前用户的会话列表 */
    @GetMapping("/conversations")
    public AjaxResult conversations()
    {
        return success(conversationService.listConversations(getUserId()));
    }

    /** 创建会话 */
    @PostMapping("/conversations")
    public AjaxResult createConversation(@RequestBody ConversationRequest request)
    {
        AiConversation conversation = conversationService.createConversation(
                getUserId(), request.getTitle(), request.getRoleCode(), getUsername());
        return success(conversation);
    }

    /** 修改会话标题或角色 */
    @PutMapping("/conversations")
    public AjaxResult updateConversation(@RequestBody ConversationRequest request)
    {
        if (request.getConversationId() == null)
        {
            throw new ServiceException("会话ID不能为空");
        }
        AiConversation own = conversationService.getOwnConversation(request.getConversationId(), getUserId());
        if (own == null)
        {
            throw new ServiceException("会话不存在");
        }
        AiConversation update = new AiConversation();
        update.setConversationId(request.getConversationId());
        update.setUserId(getUserId());
        update.setUpdateBy(getUsername());
        update.setUpdateTime(DateUtils.getNowDate());
        if (StringUtils.isNotEmpty(request.getTitle()))
        {
            update.setTitle(StringUtils.substring(request.getTitle().trim(), 0, 200));
        }
        if (StringUtils.isNotEmpty(request.getRoleCode()))
        {
            update.setRoleCode(AiPromptRole.of(request.getRoleCode()).getCode());
        }
        return toAjax(conversationService.updateConversation(update));
    }

    /** 删除会话（逻辑删除并清理消息） */
    @DeleteMapping("/conversations/{ids}")
    public AjaxResult removeConversations(@PathVariable Long[] ids)
    {
        return toAjax(conversationService.deleteConversations(ids, getUserId()));
    }

    /** 清空会话消息 */
    @DeleteMapping("/conversations/{conversationId}/messages")
    public AjaxResult clearMessages(@PathVariable Long conversationId)
    {
        return toAjax(conversationService.clearMessages(conversationId, getUserId()));
    }

    /** 查询会话消息 */
    @GetMapping("/messages/{conversationId}")
    public AjaxResult messages(@PathVariable Long conversationId)
    {
        return success(conversationService.listMessages(conversationId, getUserId(), 100));
    }

    /**
     * 流式对话（SSE）
     * <p>
     * 事件格式：data: {"type":"delta","content":"..."}\n\n
     * 结束事件：data: {"type":"done","conversationId":1,"messageId":2,"latencyMs":123}\n\n
     * 错误事件：data: {"type":"error","message":"..."}\n\n
     */
    @PostMapping("/completions")
    public Object completions(@Valid @RequestBody ChatRequest request, HttpServletResponse response)
    {
        IAiChatService.ChatSession session;
        try
        {
            session = aiChatService.startChat(request, getUserId(), getUsername());
        }
        catch (ServiceException e)
        {
            return AjaxResult.error(e.getMessage());
        }
        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE + ";charset=" + StandardCharsets.UTF_8.name());
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("X-Accel-Buffering", "no");
        return (StreamingResponseBody) out ->
        {
            aiChatService.stream(session, event ->
            {
                String payload = "data: " + JSON.toJSONString(event) + "\n\n";
                try
                {
                    out.write(payload.getBytes(StandardCharsets.UTF_8));
                    out.flush();
                }
                catch (IOException e)
                {
                    log.debug("客户端已断开，SSE 事件写入终止：{}", e.getMessage());
                }
            });
            try
            {
                out.write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
            catch (IOException e)
            {
                log.debug("客户端已断开，SSE 结束标记写入失败：{}", e.getMessage());
            }
        };
    }

    /** 非流式对话（适合脚本或第三方系统集成） */
    @PostMapping("/completions/sync")
    public AjaxResult completionsSync(@Valid @RequestBody ChatRequest request)
    {
        return success(aiChatService.chatSync(request, getUserId(), getUsername()));
    }

    /** 查询 AI 调用日志 */
    @PreAuthorize("@ss.hasPermi('ai:log:list')")
    @GetMapping("/logs")
    public TableDataInfo logs(AiChatLog chatLog)
    {
        startPage();
        return getDataTable(aiChatService.listLogs(chatLog));
    }

    /** 删除 AI 调用日志 */
    @PreAuthorize("@ss.hasPermi('ai:log:remove')")
    @Log(title = "AI调用日志", businessType = BusinessType.DELETE)
    @DeleteMapping("/logs/{ids}")
    public AjaxResult removeLogs(@PathVariable Long[] ids)
    {
        return toAjax(aiChatService.deleteLogs(ids));
    }

    /** 会话创建/修改请求体 */
    public static class ConversationRequest
    {
        private Long conversationId;
        private String title;
        private String roleCode;

        public Long getConversationId()
        {
            return conversationId;
        }

        public void setConversationId(Long conversationId)
        {
            this.conversationId = conversationId;
        }

        public String getTitle()
        {
            return title;
        }

        public void setTitle(String title)
        {
            this.title = title;
        }

        public String getRoleCode()
        {
            return roleCode;
        }

        public void setRoleCode(String roleCode)
        {
            this.roleCode = roleCode;
        }
    }
}
