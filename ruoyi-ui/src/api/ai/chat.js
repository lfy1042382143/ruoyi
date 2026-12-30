import request from '@/utils/request'
import { getToken } from '@/utils/auth'

const baseUrl = import.meta.env.VITE_APP_BASE_API || ''

// 获取 AI 前端配置（模型、可用角色、限流）
export function getAiConfig() {
  return request({ url: '/ai/chat/config', method: 'get' })
}

// 获取提示词角色列表
export function listAiRoles() {
  return request({ url: '/ai/chat/roles', method: 'get' })
}

// 查询会话列表
export function listConversations() {
  return request({ url: '/ai/chat/conversations', method: 'get' })
}

// 创建会话
export function createConversation(data) {
  return request({ url: '/ai/chat/conversations', method: 'post', data })
}

// 修改会话标题或角色
export function updateConversation(data) {
  return request({ url: '/ai/chat/conversations', method: 'put', data })
}

// 删除会话
export function delConversations(ids) {
  return request({ url: '/ai/chat/conversations/' + ids, method: 'delete' })
}

// 清空会话消息
export function clearConversationMessages(conversationId) {
  return request({ url: '/ai/chat/conversations/' + conversationId + '/messages', method: 'delete' })
}

// 查询会话消息
export function listMessages(conversationId) {
  return request({ url: '/ai/chat/messages/' + conversationId, method: 'get' })
}

// 非流式对话
export function syncCompletion(data) {
  return request({ url: '/ai/chat/completions/sync', method: 'post', data })
}

// 查询调用日志
export function listChatLogs(query) {
  return request({ url: '/ai/chat/logs', method: 'get', params: query })
}

// 删除调用日志
export function delChatLogs(ids) {
  return request({ url: '/ai/chat/logs/' + ids, method: 'delete' })
}

/**
 * 流式对话（SSE）
 * 使用原生 fetch 读取 ReadableStream，逐段回调后端输出的 delta 事件
 */
export async function streamCompletion(data, { onDelta, onDone, onError, signal } = {}) {
  const response = await fetch(baseUrl + '/ai/chat/completions', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json;charset=utf-8',
      'Authorization': 'Bearer ' + getToken()
    },
    body: JSON.stringify(data),
    signal
  })

  const contentType = response.headers.get('content-type') || ''
  if (!response.ok) {
    throw new Error('请求失败（HTTP ' + response.status + '）')
  }
  // 若后端在流式开始前返回 AjaxResult 错误（例如未配置 API Key），按 JSON 解析
  if (!contentType.includes('text/event-stream')) {
    const result = await response.json()
    throw new Error(result.msg || 'AI 服务不可用')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  const handleEvent = (raw) => {
    const line = raw.trim()
    if (!line.startsWith('data:')) return
    const payload = line.slice(5).trim()
    if (!payload || payload === '[DONE]') return
    let event
    try {
      event = JSON.parse(payload)
    } catch {
      return
    }
    if (event.type === 'delta') {
      onDelta?.(event.content || '')
    } else if (event.type === 'done') {
      onDone?.(event)
    } else if (event.type === 'error') {
      onError?.(new Error(event.message || 'AI 生成失败'))
    }
  }

  while (true) {
    const { value, done } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    const lines = buffer.split('\n')
    buffer = lines.pop() || ''
    lines.forEach(handleEvent)
  }
  if (buffer.trim()) handleEvent(buffer)
}
