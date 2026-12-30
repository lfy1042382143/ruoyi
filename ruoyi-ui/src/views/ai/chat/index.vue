<template>
  <div class="app-container ai-chat-page">
    <!-- 顶部工具条 -->
    <div class="ai-toolbar">
      <div class="ai-toolbar-left">
        <span class="ai-title">AI 智能助手</span>
        <el-tag v-if="config.model" size="small" type="info" effect="plain">{{ config.model }}</el-tag>
        <el-tag v-if="config.apiKeyConfigured" size="small" type="success" effect="plain">已就绪</el-tag>
        <el-tag v-else size="small" type="warning" effect="plain">未配置 API Key</el-tag>
      </div>
      <div class="ai-toolbar-right">
        <el-select v-model="roleCode" size="small" style="width: 165px" placeholder="选择角色">
          <el-option v-for="role in roles" :key="role.code" :label="role.name" :value="role.code">
            <span>{{ role.name }}</span>
            <span class="ai-role-desc">{{ role.description }}</span>
          </el-option>
        </el-select>
        <el-button size="small" type="primary" plain icon="Plus" @click="handleNew">新对话</el-button>
        <el-button
          v-if="currentConversationId && messages.length"
          size="small"
          plain
          icon="Delete"
          @click="handleClear"
        >清空记录</el-button>
      </div>
    </div>

    <div v-if="!config.enabled" class="ai-alert">
      <el-alert type="warning" :closable="false"
        title="AI 功能当前未启用，请在后端 application.yml 中配置 ruoyi.ai.enabled=true 与 API Key" />
    </div>
    <div v-else-if="!config.apiKeyConfigured" class="ai-alert">
      <el-alert type="info" :closable="false"
        title="未检测到 AI_API_KEY 环境变量：可通过设置环境变量 AI_API_KEY（或将 ruoyi.ai.base-url 指向本地 Ollama 等无需密钥的服务）启用对话" />
    </div>

    <div class="ai-workspace">
      <!-- 左侧会话列表 -->
      <aside class="ai-sidebar">
        <div class="ai-sidebar-header">
          <span>会话记录</span>
          <span class="ai-count">{{ conversations.length }}</span>
        </div>
        <div class="ai-conversation-list" v-loading="loadingConversations">
          <el-empty v-if="!conversations.length" description="暂无会话" :image-size="60" />
          <div
            v-for="item in conversations"
            :key="item.conversationId"
            class="ai-conversation-item"
            :class="{ active: item.conversationId === currentConversationId }"
            @click="handleSelect(item)"
          >
            <div class="ai-conversation-title" :title="item.title">{{ item.title }}</div>
            <div class="ai-conversation-meta">
              <span>{{ roleName(item.roleCode) }} · {{ item.messageCount || 0 }} 条</span>
              <span class="ai-conversation-actions" @click.stop>
                <el-icon title="重命名" @click="handleRename(item)"><Edit /></el-icon>
                <el-icon title="删除" class="ai-danger-icon" @click="handleDelete(item)"><Delete /></el-icon>
              </span>
            </div>
          </div>
        </div>
      </aside>

      <!-- 右侧对话区 -->
      <section class="ai-main">
        <div ref="scrollRef" class="ai-messages">
          <div v-if="!messages.length" class="ai-welcome">
            <div class="ai-welcome-icon">✦</div>
            <h2>你好，我是若依 AI 助手</h2>
            <p>选择一个角色开始提问，支持流式输出、上下文记忆与代码高亮展示</p>
            <div class="ai-role-cards">
              <div
                v-for="role in roles"
                :key="role.code"
                class="ai-role-card"
                :class="{ selected: role.code === roleCode }"
                @click="roleCode = role.code"
              >
                <div class="ai-role-card-name">{{ role.name }}</div>
                <div class="ai-role-card-desc">{{ role.description }}</div>
              </div>
            </div>
          </div>

          <div v-for="(msg, index) in messages" :key="msg.key || index" class="ai-message" :class="'ai-message-' + msg.role">
            <div class="ai-avatar">{{ msg.role === 'user' ? '我' : '✦' }}</div>
            <div class="ai-bubble">
              <div class="ai-bubble-meta">
                <span>{{ msg.role === 'user' ? '我' : roleName(msg.roleCode || roleCode) }}</span>
                <span v-if="msg.latencyMs">{{ (msg.latencyMs / 1000).toFixed(1) }}s</span>
                <el-button
                  v-if="msg.role === 'assistant' && msg.content && !msg.streaming"
                  link
                  size="small"
                  icon="CopyDocument"
                  class="ai-copy-btn"
                  @click="handleCopy(msg.content)"
                >复制</el-button>
              </div>
              <div v-if="msg.streaming && !msg.content" class="ai-thinking">正在思考...</div>
              <div v-else class="ai-markdown" v-html="formatContent(msg.content)"></div>
              <span v-if="msg.streaming" class="ai-cursor"></span>
            </div>
          </div>
        </div>

        <!-- 输入区 -->
        <div class="ai-input-area">
          <div class="ai-input-box">
            <el-input
              v-model="inputText"
              type="textarea"
              :rows="3"
              resize="none"
              :disabled="streaming"
              placeholder="输入你的问题...（Enter 发送，Shift + Enter 换行）"
              @keydown="handleKeydown"
            />
            <div class="ai-input-footer">
              <span class="ai-hint">内容将随会话保存，仅自己可见 · 支持 Markdown 输出</span>
              <div>
                <el-button v-if="streaming" size="small" type="danger" plain @click="handleStop">停止生成</el-button>
                <el-button
                  v-else
                  size="small"
                  type="primary"
                  icon="Promotion"
                  :disabled="!inputText.trim() || !config.enabled"
                  @click="sendMessage"
                >发送</el-button>
              </div>
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getAiConfig, listConversations, createConversation, updateConversation,
  delConversations, clearConversationMessages, listMessages, streamCompletion
} from '@/api/ai/chat'

const config = ref({ enabled: true, apiKeyConfigured: false, model: '', roles: [] })
const roles = computed(() => config.value.roles || [])
const conversations = ref([])
const currentConversationId = ref(null)
const messages = ref([])
const roleCode = ref('general')
const inputText = ref('')
const loadingConversations = ref(false)
const streaming = ref(false)
const abortController = ref(null)
const scrollRef = ref(null)

onMounted(async () => {
  await loadConfig()
  await loadConversations()
})

function roleName(code) {
  return roles.value.find(r => r.code === code)?.name || '通用助手'
}

async function loadConfig() {
  try {
    const res = await getAiConfig()
    config.value = res.data || {}
    if (roles.value.length && !roles.value.some(r => r.code === roleCode.value)) {
      roleCode.value = roles.value[0].code
    }
  } catch (e) {
    ElMessage.error('加载 AI 配置失败：' + e.message)
  }
}

async function loadConversations() {
  loadingConversations.value = true
  try {
    const res = await listConversations()
    conversations.value = res.data || []
  } catch (e) {
    ElMessage.error('加载会话失败：' + e.message)
  } finally {
    loadingConversations.value = false
  }
}

function handleNew() {
  if (streaming.value) return
  currentConversationId.value = null
  messages.value = []
  inputText.value = ''
}

async function handleSelect(item) {
  if (streaming.value) return
  currentConversationId.value = item.conversationId
  roleCode.value = item.roleCode || 'general'
  try {
    const res = await listMessages(item.conversationId)
    messages.value = (res.data || []).map(m => ({ ...m, key: m.messageId }))
    scrollToBottom()
  } catch (e) {
    ElMessage.error('加载消息失败：' + e.message)
  }
}

async function handleRename(item) {
  try {
    const { value } = await ElMessageBox.prompt('请输入新的会话标题', '重命名会话', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputValue: item.title,
      inputValidator: v => (v && v.trim().length > 0) ? true : '标题不能为空'
    })
    await updateConversation({ conversationId: item.conversationId, title: value.trim() })
    item.title = value.trim()
    ElMessage.success('已重命名')
  } catch (e) {
    if (e !== 'cancel' && e.action !== 'cancel') ElMessage.error(e.message || '操作失败')
  }
}

async function handleDelete(item) {
  try {
    await ElMessageBox.confirm('确定删除该会话及其全部消息吗？', '提示', {
      type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消'
    })
    await delConversations(item.conversationId)
    conversations.value = conversations.value.filter(c => c.conversationId !== item.conversationId)
    if (currentConversationId.value === item.conversationId) handleNew()
    ElMessage.success('已删除')
  } catch (e) {
    if (e !== 'cancel' && e.action !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

async function handleClear() {
  if (!currentConversationId.value) return
  try {
    await ElMessageBox.confirm('确定清空当前会话记录吗？', '提示', {
      type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消'
    })
    await clearConversationMessages(currentConversationId.value)
    messages.value = []
    await loadConversations()
    ElMessage.success('已清空')
  } catch (e) {
    if (e !== 'cancel' && e.action !== 'cancel') ElMessage.error(e.message || '操作失败')
  }
}

function handleKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    sendMessage()
  }
}

async function sendMessage() {
  const text = inputText.value.trim()
  if (!text || streaming.value || !config.value.enabled) return
  inputText.value = ''
  streaming.value = true
  abortController.value = new AbortController()

  const userMsg = { key: 'u-' + Date.now(), role: 'user', content: text }
  const assistantMsg = { key: 'a-' + Date.now(), role: 'assistant', content: '', streaming: true, roleCode: roleCode.value }
  messages.value.push(userMsg, assistantMsg)
  scrollToBottom()

  try {
    await streamCompletion(
      { conversationId: currentConversationId.value, content: text, roleCode: roleCode.value },
      {
        signal: abortController.value.signal,
        onDelta: chunk => {
          assistantMsg.content += chunk
          scrollToBottom()
        },
        onDone: event => {
          assistantMsg.streaming = false
          assistantMsg.messageId = event.messageId
          assistantMsg.latencyMs = event.latencyMs
          currentConversationId.value = event.conversationId
          loadConversations()
        },
        onError: err => {
          assistantMsg.streaming = false
          if (!assistantMsg.content) assistantMsg.content = '**生成失败：** ' + err.message
          ElMessage.error(err.message)
        }
      }
    )
    assistantMsg.streaming = false
  } catch (err) {
    assistantMsg.streaming = false
    if (err.name === 'AbortError') {
      if (assistantMsg.content) assistantMsg.content += '\n\n*（已停止生成）*'
    } else {
      if (!assistantMsg.content) assistantMsg.content = '**请求失败：** ' + err.message
      ElMessage.error(err.message)
    }
  } finally {
    streaming.value = false
    abortController.value = null
  }
}

function handleStop() {
  abortController.value?.abort()
}

async function handleCopy(content) {
  try {
    await navigator.clipboard.writeText(content)
    ElMessage.success('已复制到剪贴板')
  } catch {
    ElMessage.warning('复制失败，请手动选择文本')
  }
}

function scrollToBottom() {
  nextTick(() => {
    const el = scrollRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

/** 轻量 Markdown 渲染：先 HTML 转义再处理常用语法，避免 XSS */
function escapeHtml(str) {
  return String(str || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

function formatContent(text) {
  let html = escapeHtml(text)
  html = html.replace(/```([\w+-]*)\n?([\s\S]*?)```/g, (_, lang, code) =>
    `<pre class="ai-code" data-lang="${lang}"><code>${code.replace(/\n$/, '')}</code></pre>`)
  html = html.replace(/`([^`\n]+)`/g, '<code class="ai-inline-code">$1</code>')
  html = html.replace(/^####\s+(.*)$/gm, '<h5>$1</h5>')
  html = html.replace(/^###\s+(.*)$/gm, '<h4>$1</h4>')
  html = html.replace(/^##\s+(.*)$/gm, '<h3>$1</h3>')
  html = html.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
  html = html.replace(/^\s*[-*]\s+(.*)$/gm, '<li>$1</li>')
  html = html.replace(/(<li>[\s\S]*?<\/li>)\n?(?=<li>|$)/g, '$1\n')
  html = html.replace(/((?:<li>[\s\S]*?<\/li>\n?)+)/g, '<ul>$1</ul>')
  html = html.replace(/\n(?!<\/?(?:pre|ul|h[3-5]))/g, '<br>')
  return html
}
</script>

<style scoped lang="scss">
.ai-chat-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 84px);
  min-height: 520px;
  padding: 12px 16px;
  box-sizing: border-box;
}

.ai-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  margin-bottom: 10px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
}
.ai-toolbar-left, .ai-toolbar-right { display: flex; align-items: center; gap: 8px; }
.ai-title { font-size: 16px; font-weight: 600; }
.ai-role-desc { float: right; color: var(--el-text-color-secondary); font-size: 12px; max-width: 190px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ai-alert { margin-bottom: 8px; }

.ai-workspace {
  display: flex;
  flex: 1;
  min-height: 0;
  gap: 12px;
}

.ai-sidebar {
  width: 250px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  overflow: hidden;
}
.ai-sidebar-header {
  padding: 12px 14px;
  font-size: 13px;
  font-weight: 600;
  border-bottom: 1px solid var(--el-border-color-lighter);
  display: flex;
  justify-content: space-between;
}
.ai-count { color: var(--el-text-color-secondary); font-weight: 400; }
.ai-conversation-list { flex: 1; overflow-y: auto; padding: 6px; }
.ai-conversation-item {
  padding: 9px 10px;
  border-radius: 6px;
  cursor: pointer;
  margin-bottom: 4px;
  transition: background .15s;
  &:hover { background: var(--el-fill-color-light); }
  &.active { background: var(--el-color-primary-light-9); }
}
.ai-conversation-title {
  font-size: 13px;
  line-height: 18px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ai-conversation-meta {
  margin-top: 4px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 11px;
  color: var(--el-text-color-secondary);
}
.ai-conversation-actions { display: none; gap: 8px; }
.ai-conversation-item:hover .ai-conversation-actions { display: flex; }
.ai-conversation-actions .el-icon:hover { color: var(--el-color-primary); }
.ai-danger-icon:hover { color: var(--el-color-danger) !important; }

.ai-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  overflow: hidden;
}
.ai-messages { flex: 1; overflow-y: auto; padding: 20px 24px; }

.ai-welcome { text-align: center; padding: 60px 20px 30px; }
.ai-welcome-icon {
  width: 54px; height: 54px; line-height: 54px; margin: 0 auto 14px;
  font-size: 28px; border-radius: 14px; color: #fff;
  background: linear-gradient(135deg, var(--el-color-primary), #7c3aed);
}
.ai-welcome h2 { margin: 0 0 8px; font-size: 20px; }
.ai-welcome p { margin: 0 0 24px; color: var(--el-text-color-secondary); font-size: 13px; }
.ai-role-cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(165px, 1fr)); gap: 10px; max-width: 760px; margin: 0 auto; }
.ai-role-card {
  text-align: left; padding: 12px; border-radius: 8px; cursor: pointer;
  border: 1px solid var(--el-border-color-lighter); transition: all .15s;
  &:hover, &.selected { border-color: var(--el-color-primary); background: var(--el-color-primary-light-9); }
}
.ai-role-card-name { font-size: 13px; font-weight: 600; margin-bottom: 4px; }
.ai-role-card-desc { font-size: 11px; color: var(--el-text-color-secondary); line-height: 16px; }

.ai-message { display: flex; gap: 12px; margin-bottom: 20px; }
.ai-message-user { flex-direction: row-reverse; }
.ai-avatar {
  width: 34px; height: 34px; flex-shrink: 0; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  font-size: 13px; font-weight: 600; color: #fff;
  background: linear-gradient(135deg, var(--el-color-primary), #7c3aed);
}
.ai-message-user .ai-avatar { background: var(--el-color-info); }
.ai-bubble { max-width: min(80%, 820px); min-width: 80px; }
.ai-message-user .ai-bubble { display: flex; flex-direction: column; align-items: flex-end; }
.ai-bubble-meta {
  font-size: 11px; color: var(--el-text-color-secondary); margin-bottom: 5px;
  display: flex; align-items: center; gap: 8px;
}
.ai-copy-btn { padding: 0; height: 18px; font-size: 11px; }
.ai-message-user .ai-markdown {
  background: var(--el-color-primary-light-9); border-radius: 8px 2px 8px 8px;
}
.ai-markdown {
  background: var(--el-fill-color-light);
  padding: 10px 14px;
  border-radius: 2px 8px 8px 8px;
  font-size: 14px;
  line-height: 1.7;
  word-break: break-word;
}
.ai-thinking { color: var(--el-text-color-secondary); font-size: 13px; }
.ai-cursor {
  display: inline-block; width: 7px; height: 15px; vertical-align: -2px;
  background: var(--el-color-primary); animation: ai-blink 1s infinite;
}
@keyframes ai-blink { 50% { opacity: 0; } }

.ai-markdown :deep(.ai-code) {
  background: #1e1e2e; color: #e0e0f0; padding: 10px 12px;
  border-radius: 6px; overflow-x: auto; margin: 8px 0;
  font-size: 12px; line-height: 1.5;
}
.ai-markdown :deep(.ai-inline-code) {
  background: var(--el-color-primary-light-8); padding: 1px 5px; border-radius: 3px; font-size: 12px;
}
.ai-markdown :deep(h3), .ai-markdown :deep(h4), .ai-markdown :deep(h5) { margin: 10px 0 4px; }
.ai-markdown :deep(ul) { margin: 6px 0; padding-left: 20px; }

.ai-input-area { padding: 12px 20px 16px; border-top: 1px solid var(--el-border-color-lighter); }
.ai-input-box {
  border: 1px solid var(--el-border-color);
  border-radius: 8px;
  padding: 8px 10px 6px;
  transition: border-color .15s;
  &:focus-within { border-color: var(--el-color-primary); }
  :deep(.el-textarea__inner) { box-shadow: none !important; padding: 4px 2px; }
}
.ai-input-footer { display: flex; justify-content: space-between; align-items: center; margin-top: 6px; }
.ai-hint { font-size: 11px; color: var(--el-text-color-secondary); }
</style>
