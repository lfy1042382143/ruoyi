<template>
  <div class="app-container">
    <el-form :model="queryParams" :inline="true" v-show="showSearch">
      <el-form-item label="用户名称" prop="userName">
        <el-input v-model="queryParams.userName" placeholder="请输入用户名称" clearable style="width: 180px"
                  @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="角色" prop="roleCode">
        <el-select v-model="queryParams.roleCode" placeholder="全部角色" clearable style="width: 160px">
          <el-option v-for="role in roles" :key="role.code" :label="role.name" :value="role.code" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 130px">
          <el-option label="成功" value="0" />
          <el-option label="失败" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="danger" plain icon="Delete" :disabled="multiple"
                   v-hasPermi="['ai:log:remove']" @click="handleDelete">删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="logList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="日志ID" prop="logId" width="90" align="center" />
      <el-table-column label="用户" prop="userName" width="110" />
      <el-table-column label="角色" width="120">
        <template #default="scope">{{ roleName(scope.row.roleCode) }}</template>
      </el-table-column>
      <el-table-column label="模型" prop="model" width="150" :show-overflow-tooltip="true" />
      <el-table-column label="用户输入" prop="prompt" :show-overflow-tooltip="true" min-width="180" />
      <el-table-column label="耗时(ms)" prop="latencyMs" width="100" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'" size="small">
            {{ scope.row.status === '0' ? '成功' : '失败' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="错误信息" prop="errorMsg" :show-overflow-tooltip="true" min-width="140" />
      <el-table-column label="调用时间" prop="createTime" width="160" />
      <el-table-column label="操作" width="100" align="center" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleView(scope.row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
                v-model:limit="queryParams.pageSize" @pagination="getList" />

    <el-dialog title="AI 调用详情" v-model="detailOpen" width="720px" append-to-body>
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="会话ID">{{ detail.conversationId }}</el-descriptions-item>
        <el-descriptions-item label="用户">{{ detail.userName }}</el-descriptions-item>
        <el-descriptions-item label="角色">{{ roleName(detail.roleCode) }}</el-descriptions-item>
        <el-descriptions-item label="模型">{{ detail.model }}</el-descriptions-item>
        <el-descriptions-item label="耗时">{{ detail.latencyMs }} ms</el-descriptions-item>
        <el-descriptions-item label="时间">{{ detail.createTime }}</el-descriptions-item>
      </el-descriptions>
      <div class="ai-log-block">
        <div class="ai-log-label">用户输入</div>
        <pre>{{ detail.prompt }}</pre>
      </div>
      <div class="ai-log-block" v-if="detail.completion">
        <div class="ai-log-label">模型输出</div>
        <pre>{{ detail.completion }}</pre>
      </div>
      <div class="ai-log-block" v-if="detail.errorMsg">
        <div class="ai-log-label">错误信息</div>
        <pre class="ai-log-error">{{ detail.errorMsg }}</pre>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAiConfig, listChatLogs, delChatLogs } from '@/api/ai/chat'

const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const logList = ref([])
const roles = ref([])
const ids = ref([])
const multiple = ref(true)
const detailOpen = ref(false)
const detail = ref({})
const queryParams = ref({ pageNum: 1, pageSize: 10, userName: '', roleCode: '', status: '' })

onMounted(async () => {
  try {
    const res = await getAiConfig()
    roles.value = res.data?.roles || []
  } catch { /* 角色列表仅用于展示 */ }
  getList()
})

function roleName(code) {
  return roles.value.find(r => r.code === code)?.name || code || '-'
}

function getList() {
  loading.value = true
  listChatLogs(queryParams.value).then(res => {
    logList.value = res.rows || []
    total.value = res.total || 0
  }).finally(() => { loading.value = false })
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  queryParams.value = { pageNum: 1, pageSize: 10, userName: '', roleCode: '', status: '' }
  handleQuery()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.logId)
  multiple.value = !selection.length
}

function handleView(row) {
  detail.value = row
  detailOpen.value = true
}

function handleDelete(row) {
  const logIds = row?.logId ? [row.logId] : ids.value
  ElMessageBox.confirm('确定删除选中的 AI 调用日志吗？', '提示', {
    type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消'
  }).then(() => delChatLogs(logIds.join(','))).then(() => {
    getList()
    ElMessage.success('删除成功')
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
.ai-log-block { margin-top: 14px; }
.ai-log-label { font-size: 12px; font-weight: 600; color: var(--el-text-color-secondary); margin-bottom: 6px; }
.ai-log-block pre {
  margin: 0; padding: 10px; border-radius: 6px;
  background: var(--el-fill-color-light); max-height: 220px; overflow: auto;
  white-space: pre-wrap; word-break: break-word; font-size: 12px; line-height: 1.6;
}
.ai-log-error { color: var(--el-color-danger); }
</style>
