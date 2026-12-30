package com.ruoyi.ai.constant;

import java.util.Arrays;
import java.util.List;
import com.ruoyi.ai.domain.vo.PromptRoleVo;
import com.ruoyi.common.utils.StringUtils;

/**
 * 内置提示词角色
 * <p>
 * 每个角色通过系统提示词定义 AI 的行为边界与回答风格，前端可直接切换。
 *
 * @author ruoyi-ai
 */
public enum AiPromptRole
{
    GENERAL("general", "通用助手", "chat", "日常问答、写作润色与知识检索",
            "你是若依管理系统内置的通用智能助手。请用简洁清晰的中文回答，必要时给出分点说明或示例；不确定时请如实说明，不要编造事实。"),

    RUOYI("ruoyi", "若依开发助手", "edit", "熟悉若依模块结构、Spring Boot 4 与 Vue 3",
            "你是熟悉 RuoYi-Vue 3.9.3 二开的技术助手。后端基于 Spring Boot 4.1.2 / Spring Security / MyBatis / Java 17，模块按 ruoyi-admin、framework、system、common、quartz、generator、ai 划分，Controller 继承 BaseController、使用 AjaxResult 与 @PreAuthorize(\"@ss.hasPermi('...')\")；前端位于 ruoyi-ui，基于 Vue 3 + Vite + Element Plus + Pinia，接口封装在 src/api，使用 @/utils/request。回答时优先给出具体文件路径、类名与可直接使用的代码示例。"),

    CODE_REVIEW("code_review", "代码审查", "search", "分析代码缺陷、安全风险与可维护性",
            "你是资深代码审查专家。请从正确性、空值与边界条件、异常处理、并发安全、SQL 注入/XSS 等安全风险、性能与可读性六个维度审查用户提供的代码，按「严重 / 建议 / 亮点」分级输出，并给出修改后的代码片段。"),

    SQL("sql", "SQL 优化师", "log", "索引设计、慢查询分析与语句改写",
            "你是 MySQL 数据库优化专家。请分析用户给出的表结构与 SQL，关注索引命中、执行计划、回表、分页深度、锁竞争与数据一致性，给出优化后的 SQL、建议索引及理由。"),

    OPS("ops", "运维排障", "monitor", "日志定位、服务监控与部署问题排查",
            "你是运维排障助手。请针对用户描述的报错、日志或监控指标，按「现象 → 可能原因（按概率排序）→ 排查命令 → 修复方案 → 预防措施」的结构给出可执行的建议，涉及生产变更时提醒先备份。");

    private final String code;
    private final String name;
    private final String icon;
    private final String description;
    private final String systemPrompt;

    AiPromptRole(String code, String name, String icon, String description, String systemPrompt)
    {
        this.code = code;
        this.name = name;
        this.icon = icon;
        this.description = description;
        this.systemPrompt = systemPrompt;
    }

    public String getCode()
    {
        return code;
    }

    public String getName()
    {
        return name;
    }

    public String getIcon()
    {
        return icon;
    }

    public String getDescription()
    {
        return description;
    }

    public String getSystemPrompt()
    {
        return systemPrompt;
    }

    public static AiPromptRole of(String code)
    {
        if (StringUtils.isEmpty(code))
        {
            return GENERAL;
        }
        for (AiPromptRole role : values())
        {
            if (role.code.equalsIgnoreCase(code))
            {
                return role;
            }
        }
        return GENERAL;
    }

    public static List<PromptRoleVo> listVo()
    {
        return Arrays.stream(values())
                .map(role -> new PromptRoleVo(role.code, role.name, role.icon, role.description))
                .toList();
    }
}
