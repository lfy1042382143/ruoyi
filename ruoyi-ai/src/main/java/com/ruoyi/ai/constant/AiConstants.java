package com.ruoyi.ai.constant;

/**
 * AI 模块常量
 *
 * @author ruoyi-ai
 */
public class AiConstants
{
    /** SSE 事件：增量文本 */
    public static final String EVENT_DELTA = "delta";

    /** SSE 事件：生成完成 */
    public static final String EVENT_DONE = "done";

    /** SSE 事件：错误 */
    public static final String EVENT_ERROR = "error";

    /** 消息角色：系统 */
    public static final String ROLE_SYSTEM = "system";

    /** 消息角色：用户 */
    public static final String ROLE_USER = "user";

    /** 消息角色：助手 */
    public static final String ROLE_ASSISTANT = "assistant";

    /** 日志状态：成功 */
    public static final String STATUS_SUCCESS = "0";

    /** 日志状态：失败 */
    public static final String STATUS_FAIL = "1";

    /** 默认角色编码 */
    public static final String DEFAULT_ROLE = "general";

    private AiConstants()
    {
    }
}
