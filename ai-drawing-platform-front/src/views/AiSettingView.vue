<template>
  <div class="page-container ai-setting-page">
    <div class="page-header">
      <h2>AI绘图全局设置</h2>
      <p class="page-desc">配置API接口、默认参数和风格模板</p>
    </div>

    <div class="settings-layout">
      <!-- AI接口配置 -->
      <el-card class="setting-card">
        <template #header>
          <div class="card-header">
            <el-icon><Link /></el-icon>
            <span>AI接口配置</span>
          </div>
        </template>
        <el-form :model="apiForm" label-width="100px" label-position="left">
          <el-form-item label="API地址">
            <el-input v-model="apiForm.apiUrl" placeholder="请输入绘图API地址，例如 https://api.example.com/generate" />
          </el-form-item>
          <el-form-item label="接口密钥">
            <el-input v-model="apiForm.apiKey" type="password" show-password placeholder="请输入API密钥" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="handleSaveAll">
              <el-icon><Check /></el-icon> 保存配置
            </el-button>
            <el-button @click="apiForm.apiKey = ''">清除密钥</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <!-- 默认参数设置 -->
      <el-card class="setting-card">
        <template #header>
          <div class="card-header">
            <el-icon><SetUp /></el-icon>
            <span>默认绘图参数</span>
          </div>
        </template>
        <el-form :model="paramsForm" label-width="100px" label-position="left">
          <el-form-item label="默认尺寸">
            <div class="size-row">
              <el-input-number v-model="paramsForm.defaultWidth" :min="256" :max="2048" :step="64" />
              <span class="sep">×</span>
              <el-input-number v-model="paramsForm.defaultHeight" :min="256" :max="2048" :step="64" />
            </div>
          </el-form-item>
          <el-form-item label="默认步数">
            <el-slider v-model="paramsForm.defaultSteps" :min="10" :max="50" show-stops />
            <span class="slider-value">{{ paramsForm.defaultSteps }}</span>
          </el-form-item>
          <el-form-item label="默认强度">
            <el-slider v-model="paramsForm.defaultStrength" :min="0.1" :max="1.0" :step="0.05" show-stops />
            <span class="slider-value">{{ paramsForm.defaultStrength }}</span>
          </el-form-item>
          <el-form-item label="默认模型">
            <el-select v-model="paramsForm.defaultModel">
              <el-option label="GPT Image 2" value="gpt-image-2" />
              <el-option label="Gemini 3 Pro Image" value="gemini-3-pro-image-preview" />
              <el-option label="Gemini 3.1 Flash Image" value="gemini-3.1-flash-image-preview" />
            </el-select>
          </el-form-item>
        </el-form>
      </el-card>

      <!-- 通用设置 -->
      <el-card class="setting-card">
        <template #header>
          <div class="card-header">
            <el-icon><Tools /></el-icon>
            <span>通用设置</span>
          </div>
        </template>
        <el-form :model="generalForm" label-width="100px" label-position="left">
          <el-form-item label="图片格式">
            <el-radio-group v-model="generalForm.imageFormat">
              <el-radio value="png">PNG</el-radio>
              <el-radio value="jpg">JPG</el-radio>
              <el-radio value="webp">WebP</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="生成缓存">
            <el-switch v-model="generalForm.cacheEnabled" active-text="开启" inactive-text="关闭" />
            <span class="hint-text">开启后可缓存生成结果，提高重复查询速度</span>
          </el-form-item>
        </el-form>
      </el-card>

      <!-- 风格模板管理 -->
      <el-card class="setting-card">
        <template #header>
          <div class="card-header">
            <el-icon><Collection /></el-icon>
            <span>风格模板管理</span>
            <el-button size="small" type="primary" :icon="Plus" @click="handleAddTemplate" style="margin-left: auto">
              新增模板
            </el-button>
          </div>
        </template>

        <!-- 模板列表 -->
        <div v-if="templates.length > 0" class="template-list">
          <div v-for="tpl in templates" :key="tpl.id" class="template-item">
            <div class="template-info">
              <h4>{{ tpl.name }}</h4>
              <p class="tpl-prompt" :title="tpl.prompt">{{ tpl.prompt }}</p>
              <div class="tpl-meta">
                <el-tag size="small">{{ tpl.style || '插画' }}</el-tag>
                <span v-if="tpl.negativePrompt" class="tpl-negative">
                  反向: {{ tpl.negativePrompt }}
                </span>
              </div>
            </div>
            <div class="template-actions">
              <el-button size="small" :icon="Edit" @click="handleEditTemplate(tpl)">编辑</el-button>
              <el-popconfirm title="确定删除该模板？" @confirm="handleDeleteTemplate(tpl.id)">
                <template #reference>
                  <el-button size="small" type="danger" :icon="Delete">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无风格模板，点击【新增模板】创建" :image-size="80" />
      </el-card>
    </div>

    <!-- 新增/编辑模板弹窗 -->
    <el-dialog
      v-model="templateVisible"
      :title="editingTemplate ? '编辑模板' : '新增模板'"
      width="560px"
      :close-on-click-modal="false"
    >
      <el-form ref="tplFormRef" :model="templateForm" :rules="tplRules" label-position="top">
        <el-form-item label="模板名称" prop="name">
          <el-input v-model="templateForm.name" placeholder="例如：赛博朋克风格" maxlength="20" show-word-limit />
        </el-form-item>
        <el-form-item label="正向提示词" prop="prompt">
          <el-input v-model="templateForm.prompt" type="textarea" :rows="3" placeholder="描述画面内容的关键词..." maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="反向提示词">
          <el-input v-model="templateForm.negativePrompt" type="textarea" :rows="2" placeholder="不想出现的内容..." maxlength="300" show-word-limit />
        </el-form-item>
        <el-form-item label="风格分类">
          <el-select v-model="templateForm.style" style="width: 100%">
            <el-option label="二次元" value="二次元" />
            <el-option label="写实" value="写实" />
            <el-option label="国风" value="国风" />
            <el-option label="科幻" value="科幻" />
            <el-option label="插画" value="插画" />
            <el-option label="像素风" value="像素风" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="templateVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveTemplate">
          {{ editingTemplate ? '保存修改' : '添加模板' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useAiSettingsStore } from '@/stores/aiSettings'
import { ElMessage } from 'element-plus'
import {
  Link, Check, SetUp, Tools, Collection, Plus, Edit, Delete
} from '@element-plus/icons-vue'

const aiStore = useAiSettingsStore()

// ===== 状态 =====
const saving = ref(false)

// API配置表单
const apiForm = reactive({
  apiUrl: '',
  apiKey: ''
})

// 默认参数表单
const paramsForm = reactive({
  defaultWidth: 512,
  defaultHeight: 512,
  defaultSteps: 12,
  defaultStrength: 0.5,
  defaultModel: 'gpt-image-2'
})

// 通用设置表单
const generalForm = reactive({
  imageFormat: 'png',
  cacheEnabled: true
})

// 风格模板
const templates = computed(() => aiStore.settings.styleTemplates || [])

// 模板弹窗
const templateVisible = ref(false)
const editingTemplate = ref(null)
const tplFormRef = ref(null)
const templateForm = reactive({
  name: '',
  prompt: '',
  negativePrompt: '',
  style: '插画'
})

const tplRules = {
  name: [{ required: true, message: '请输入模板名称', trigger: 'blur' }],
  prompt: [{ required: true, message: '请输入提示词', trigger: 'blur' }]
}

// ===== 初始化 =====
onMounted(async () => {
  await aiStore.loadSettings()
  const s = aiStore.settings
  apiForm.apiUrl = s.apiUrl || ''
  apiForm.apiKey = s.apiKey || ''
  paramsForm.defaultWidth = s.defaultWidth || 512
  paramsForm.defaultHeight = s.defaultHeight || 512
  paramsForm.defaultSteps = s.defaultSteps || 12
  paramsForm.defaultStrength = s.defaultStrength || 0.5
  paramsForm.defaultModel = s.defaultModel || 'gpt-image-2'
  generalForm.imageFormat = s.imageFormat || 'png'
  generalForm.cacheEnabled = s.cacheEnabled !== false
})

// ===== 方法 =====
// 保存全部设置
const handleSaveAll = async () => {
  saving.value = true
  try {
    await aiStore.saveSettings({
      ...apiForm,
      ...paramsForm,
      ...generalForm
    })
    ElMessage.success('所有设置已保存')
  } catch (error) {

    console.error('请求失败:', error)
  } finally {
    saving.value = false
  }
}

// 新增模板
const handleAddTemplate = () => {
  editingTemplate.value = null
  templateForm.name = ''
  templateForm.prompt = ''
  templateForm.negativePrompt = ''
  templateForm.style = '插画'
  templateVisible.value = true
}

// 编辑模板
const handleEditTemplate = (tpl) => {
  editingTemplate.value = tpl
  templateForm.name = tpl.name
  templateForm.prompt = tpl.prompt
  templateForm.negativePrompt = tpl.negativePrompt || ''
  templateForm.style = tpl.style || '插画'
  templateVisible.value = true
}

// 保存模板
const handleSaveTemplate = async () => {
  if (!tplFormRef.value) return
  try {
    await tplFormRef.value.validate()
  } catch {
    return
  }

  try {
    if (editingTemplate.value) {
      await aiStore.updateTemplate(editingTemplate.value.id, { ...templateForm })
      ElMessage.success('模板更新成功')
    } else {
      await aiStore.addTemplate({ ...templateForm })
      ElMessage.success('模板添加成功')
    }
    templateVisible.value = false
  } catch (error) {

    console.error('请求失败:', error)
  }
}

// 删除模板
const handleDeleteTemplate = async (id) => {
  try {
    await aiStore.removeTemplate(id)
    ElMessage.success('模板删除成功')
  } catch (error) {

    console.error('请求失败:', error)
  }
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.ai-setting-page {
  max-width: 900px;
  margin: 0 auto;
}

.settings-layout {
  display: flex;
  flex-direction: column;
  gap: $spacing-md;
}

.setting-card {
  border-radius: $border-radius-lg;

  :deep(.el-card__header) {
    padding: 13px 20px;
    background: #FBFAF7;
    border-bottom: 1px solid $border-light;
  }

  .card-header {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    font-weight: 600;
    color: $text-primary;

    .el-icon { color: $primary-color; }
  }
}

.size-row {
  display: flex;
  align-items: center;
  gap: $spacing-sm;

  .sep {
    color: $text-secondary;
    font-size: $font-size-lg;
  }
}

.slider-value {
  margin-left: $spacing-md;
  color: $primary-color;
  font-weight: 600;
  min-width: 30px;
}

.hint-text {
  margin-left: $spacing-md;
  font-size: $font-size-xs;
  color: $text-secondary;
}

// 模板列表
.template-list {
  display: flex;
  flex-direction: column;
  gap: $spacing-sm;
}

.template-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  background: #FBFAF7;
  border-radius: $border-radius-md;
  transition: background-color $transition-fast, border-color $transition-fast;
  border: 1px solid $border-light;

  &:hover {
    background: #F7F5EF;
    border-color: $border-color;
  }
}

.template-info {
  flex: 1;
  min-width: 0;

  h4 {
    font-size: $font-size-md;
    font-weight: 500;
    margin-bottom: 4px;
  }

  .tpl-prompt {
    font-size: $font-size-xs;
    color: $text-secondary;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    margin-bottom: 4px;
  }

  .tpl-meta {
    display: flex;
    align-items: center;
    gap: $spacing-sm;

    .tpl-negative {
      font-size: $font-size-xs;
      color: $text-placeholder;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}

.template-actions {
  display: flex;
  gap: $spacing-sm;
  margin-left: $spacing-md;
  flex-shrink: 0;
}
</style>
