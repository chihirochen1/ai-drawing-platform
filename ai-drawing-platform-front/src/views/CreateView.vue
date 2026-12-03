<template>
  <div class="create-page">
    <div class="create-layout">
      <!-- 左侧：绘图参数配置区 -->
      <aside class="params-panel">
        <h3 class="panel-title">
          <el-icon><Setting /></el-icon> 绘图参数配置
        </h3>

        <!-- 正向提示词 -->
        <div class="param-group">
          <div class="label-row">
            <label>正向提示词 <span class="required">*</span></label>
            <el-button
              link
              type="primary"
              size="small"
              :icon="MagicStick"
              :loading="optimizingPrompt"
              @click="handleOptimizePrompt"
            >优化提示词</el-button>
          </div>
          <el-input
            v-model="positivePrompt"
            type="textarea"
            :rows="4"
            placeholder="描述你想要生成的画面内容，例如：海边日落、金色光线、写实风格、高清画质"
            maxlength="700"
            show-word-limit
          />
        </div>

        <!-- 反向提示词 -->
        <div class="param-group">
          <label>反向提示词</label>
          <el-input
            v-model="negativePrompt"
            type="textarea"
            :rows="2"
            placeholder="描述你不想出现的内容，例如：模糊、低画质、杂乱、人物变形"
            maxlength="500"
            show-word-limit
          />
        </div>

        <!-- 参考图片上传（图生图二创） -->
        <div class="param-group">
          <label>参考图片 <span class="hint">（可选，上传后AI以此图为基础进行创作）</span></label>
          <div class="ref-image-area" :class="{ 'has-image': referenceImage }">
            <div v-if="!referenceImage" class="ref-upload" @click="triggerUpload">
              <input
                ref="fileInput"
                type="file"
                accept="image/*"
                style="display: none"
                @change="handleRefImageChange"
              />
              <el-icon :size="28"><Plus /></el-icon>
              <span>上传图片</span>
            </div>
            <div v-else class="ref-preview">
              <img :src="referenceImage" alt="参考图片" />
              <div class="ref-mask">
                <el-button size="small" :icon="RefreshLeft" circle @click="clearRefImage" />
                <span class="ref-label">参考图</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 风格选择 -->
        <div class="param-group">
          <label>绘画风格</label>
          <el-select v-model="style" style="width: 100%">
            <el-option label="二次元" value="二次元" />
            <el-option label="写实" value="写实" />
            <el-option label="国风" value="国风" />
            <el-option label="科幻" value="科幻" />
            <el-option label="插画" value="插画" />
            <el-option label="像素风" value="像素风" />
            <el-option label="水彩" value="水彩" />
            <el-option label="油画" value="油画" />
          </el-select>
        </div>

        <!-- 图片尺寸 -->
        <div class="param-group">
          <label>图片尺寸</label>
          <div class="size-inputs">
            <el-input-number v-model="width" :min="256" :max="2048" :step="64" controls-position="right" />
            <span class="size-sep">×</span>
            <el-input-number v-model="height" :min="256" :max="2048" :step="64" controls-position="right" />
          </div>
        </div>

        <!-- 生成步数 -->
        <div class="param-group">
          <label>生成步数: {{ steps }}</label>
          <el-slider v-model="steps" :min="10" :max="50" :step="1" show-stops />
        </div>

        <!-- 绘画强度 -->
        <div class="param-group">
          <label>绘画强度: {{ strength }}</label>
          <el-slider v-model="strength" :min="0.1" :max="1.0" :step="0.05" show-stops />
        </div>

        <!-- AI模型选择 -->
        <div class="param-group">
          <label>AI模型</label>
          <el-select v-model="model" style="width: 100%">
            <el-option label="GPT Image 2" value="gpt-image-2" />
            <el-option label="Gemini 3 Pro Image" value="gemini-3-pro-image-preview" />
            <el-option label="Gemini 3.1 Flash Image" value="gemini-3.1-flash-image-preview" />
          </el-select>
        </div>

        <!-- 风格模板快捷选择 -->
        <div class="param-group" v-if="aiStore.settings.styleTemplates?.length">
          <label>常用风格模板</label>
          <div class="template-chips">
            <el-tag
              v-for="tpl in aiStore.settings.styleTemplates"
              :key="tpl.id"
              class="template-chip"
              type="primary"
              effect="plain"
              @click="applyTemplate(tpl)"
            >
              {{ tpl.name }}
            </el-tag>
          </div>
        </div>
      </aside>

      <!-- 中间：画布预览区 -->
      <section class="canvas-panel">
        <div class="canvas-area" :class="{ 'has-image': generatedImage }">
          <!-- 空白画布 -->
          <div v-if="!generatedImage && !generating" class="empty-canvas">
            <el-icon :size="64" color="#c0c4cc"><Picture /></el-icon>
            <p>在左侧配置参数后，点击下方按钮开始生成</p>
          </div>

          <!-- 生成中 -->
          <div v-if="generating" class="generating-state">
            <LoadingSpinner :text="progressText || 'AI正在创作中...'" />
            <div class="progress-bar">
              <div class="progress-fill" :style="{ width: progress + '%' }"></div>
            </div>
          </div>

          <!-- 生成结果 -->
          <div v-if="generatedImage && !generating" class="result-image">
            <img :src="generatedImage" alt="AI生成结果" @click="showPreview = true" />
            <div class="image-actions">
              <el-button size="small" :icon="ZoomIn" circle @click="showPreview = true" />
            </div>
          </div>
        </div>

        <!-- 底部操作按钮 -->
        <div class="canvas-actions">
          <el-button
            type="primary"
            size="large"
            :icon="Cpu"
            :loading="generating"
            @click="handleGenerate"
            class="action-btn"
          >
            {{ generating ? '生成中...' : '开始生成' }}
          </el-button>
          <el-button
            v-if="generatedImage"
            type="primary"
            size="large"
            :icon="FolderAdd"
            @click="handleSaveDraft"
            class="action-btn"
          >
            保存到草稿
          </el-button>
          <el-button
            v-if="generatedImage"
            type="primary"
            size="large"
            :icon="Promotion"
            @click="handlePublish"
            class="action-btn"
          >
            发布作品
          </el-button>
        </div>
      </section>
    </div>

    <!-- 大图预览 -->
    <ImagePreview
      v-model:visible="showPreview"
      :src="generatedImage"
      title="AI生成结果预览"
    />
  </div>
</template>

<script>
export default { name: 'CreateView' }
</script>

<script setup>
import { ref, onMounted, onUnmounted, onDeactivated, onActivated } from 'vue'
import { useRoute } from 'vue-router'
import { useAiSettingsStore } from '@/stores/aiSettings'
import { generateImage, getTaskStatus, getWorkDetail, createWork, updateWork } from '@/api/works'
import { optimizePrompt } from '@/api/prompt'
import { ElMessage } from 'element-plus'
import {
  Setting, Picture, Cpu, FolderAdd,
  Promotion, ZoomIn, Plus, RefreshLeft, MagicStick
} from '@element-plus/icons-vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import ImagePreview from '@/components/ImagePreview.vue'

const aiStore = useAiSettingsStore()

// ===== 参数状态 =====
// 注意：GPT Image 2 不使用 steps/strength，生成速度主要受图片尺寸影响
const positivePrompt = ref('')
const negativePrompt = ref('')
const optimizingPrompt = ref(false)
const style = ref('插画')
const width = ref(512)   // 小尺寸生成更快，512x512 约 20-40s
const height = ref(512)
const steps = ref(12)     // GPT Image 2 忽略此参数
const strength = ref(0.5) // GPT Image 2 忽略此参数
const model = ref('gpt-image-2')

// ===== 生成状态 =====
const generating = ref(false)
const generatedImage = ref('')
const generatedWorkId = ref('')
const currentSeed = ref(0)
const showPreview = ref(false)
const progress = ref(0)
const progressText = ref('')

// ===== 参考图片（图生图二创） =====
const fileInput = ref(null)
const referenceImage = ref('')

// 轮询定时器与状态
let pollTimer = null
let pollInFlight = false       // 防止上一次请求未返回就发下一次
let pollDeadline = 0           // 轮询超时时间点
let progressTimer = null       // 进度条重置定时器
const POLL_MAX_DURATION = 10 * 60 * 1000  // 最长轮询 10 分钟

// ===== 初始化默认参数 =====
const route = useRoute()
let firstActivated = true

// 从 AI 设置同步默认参数
const applySettings = () => {
  const s = aiStore.settings
  if (s.defaultWidth) width.value = s.defaultWidth
  if (s.defaultHeight) height.value = s.defaultHeight
  if (s.defaultSteps) steps.value = s.defaultSteps
  if (s.defaultStrength) strength.value = s.defaultStrength
  if (s.defaultModel) model.value = s.defaultModel
}

// keep-alive 缓存页面，回到创作页时重新读取设置，避免改了默认值不生效
onActivated(async () => {
  if (firstActivated) {
    firstActivated = false
    return  // 首次由 onMounted 处理（含 editId 回填）
  }
  await aiStore.loadSettings()
  applySettings()
})

onMounted(async () => {
  await aiStore.loadSettings()
  applySettings()

  // "重新生成"入口：从原作品回填提示词与生成参数
  const editId = route.query.editId
  if (editId) {
    try {
      const res = await getWorkDetail(editId)
      const work = res.data
      positivePrompt.value = work.prompt || ''
      negativePrompt.value = work.negativePrompt || ''
      style.value = work.style || style.value
      width.value = work.width || width.value
      height.value = work.height || height.value
      steps.value = work.steps || steps.value
      strength.value = work.strength || strength.value
      model.value = work.model || model.value
      ElMessage.success('已载入原作品参数，可修改后重新生成')
    } catch {
      ElMessage.warning('载入原作品失败，使用默认参数')
    }
  }

  // 如果使用 GPT Image 2 模型（忽略 steps/strength），给出提示
  if (model.value === 'gpt-image-2') {
    console.log('GPT Image 2 模型：steps/strength 参数将被忽略，生成速度由图片尺寸决定')
  }
})

// 优化提示词（调用 AI 接口，成功后回填）
const handleOptimizePrompt = async () => {
  if (!positivePrompt.value.trim()) {
    ElMessage.warning('请先填写正向提示词')
    return
  }
  optimizingPrompt.value = true
  try {
    const res = await optimizePrompt(positivePrompt.value)
    const optimized = res.data?.optimizedPrompt
    if (optimized) {
      positivePrompt.value = optimized
      ElMessage.success('提示词已优化')
    } else {
      ElMessage.warning('优化结果为空，请稍后重试')
    }
  } catch (error) {
    if (!error.response || error.response.status === 404) {
      ElMessage.warning('提示词优化服务正在接入中，敬请期待')
    }
  } finally {
    optimizingPrompt.value = false
  }
}

// 应用风格模板
const applyTemplate = (tpl) => {
  positivePrompt.value = tpl.prompt
  negativePrompt.value = tpl.negativePrompt || ''
  if (tpl.style) style.value = tpl.style
  ElMessage.success(`已应用模板: ${tpl.name}`)
}

// 清理轮询与相关定时器
const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
  if (progressTimer) {
    clearTimeout(progressTimer)
    progressTimer = null
  }
}

// 页面离开/组件销毁时停止轮询，避免后台持续请求和跨页面弹提示
onDeactivated(stopPolling)
onUnmounted(stopPolling)

// 参考图片上传
const triggerUpload = () => {
  fileInput.value?.click()
}

const handleRefImageChange = (e) => {
  const file = e.target.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过10MB')
    return
  }
  const reader = new FileReader()
  reader.onload = (ev) => {
    referenceImage.value = ev.target.result
  }
  reader.onerror = () => ElMessage.error('参考图片读取失败')
  reader.readAsDataURL(file)
  // 重置input以支持重复选择同一文件
  e.target.value = ''
}

const clearRefImage = () => {
  referenceImage.value = ''
}

// 开始生成（异步任务+轮询模式）
const handleGenerate = async () => {
  if (!positivePrompt.value.trim()) {
    ElMessage.warning('请先填写正向提示词')
    return
  }

  generating.value = true
  generatedImage.value = ''
  generatedWorkId.value = ''
  progress.value = 0
  progressText.value = '正在提交生成任务...'
  stopPolling()

  try {
    // Step 1: 提交任务，立即获取 taskId
    const createRes = await generateImage({
      prompt: positivePrompt.value,
      negativePrompt: negativePrompt.value,
      style: style.value,
      width: width.value,
      height: height.value,
      steps: steps.value,
      strength: strength.value,
      model: model.value,
      image: referenceImage.value || undefined
    })
    const taskId = createRes.data.taskId
    const pollMs = (createRes.data.pollInterval || 2) * 1000
    progress.value = 5
    progressText.value = '任务已提交，正在排队...'
    ElMessage.info('任务已提交，AI正在生成中...')

    // Step 2: 轮询任务状态（间隔由后端配置下发）
    pollInFlight = false
    pollDeadline = Date.now() + POLL_MAX_DURATION
    pollTimer = setInterval(async () => {
      // 上一次请求还没返回 → 跳过本次，避免并发乱序
      if (pollInFlight) return
      // 超过最大时长 → 停止轮询，避免永久转圈
      if (Date.now() > pollDeadline) {
        stopPolling()
        generating.value = false
        progressText.value = ''
        ElMessage.warning('生成超时，请稍后到我的作品查看')
        return
      }

      pollInFlight = true
      try {
        const statusRes = await getTaskStatus(taskId)
        const task = statusRes.data

        if (task.progress) {
          progress.value = task.progress
        }

        if (task.status === 'completed') {
          stopPolling()
          // result 字段异常时也要退出生成状态，不能永久卡住
          const result = task.result || {}
          generatedImage.value = result.imageUrl || ''
          generatedWorkId.value = result.workId || ''
          progress.value = 100
          progressText.value = ''
          generating.value = false
          if (generatedWorkId.value) {
            ElMessage.success(`生成完成！已自动保存到草稿箱，耗时 ${result.generateTime || '未知'}`)
          } else {
            ElMessage.success(`生成完成！耗时 ${result.generateTime || '未知'}`)
          }
          progressTimer = setTimeout(() => { progress.value = 0 }, 500)
        } else if (task.status === 'failed') {
          stopPolling()
          progress.value = 0
          progressText.value = ''
          generating.value = false
          ElMessage.error(`生成失败: ${task.error || '未知原因'}`)
        } else if (task.status === 'processing') {
          progressText.value = 'AI正在创作中...'
        }
      } catch (pollErr) {
        // 单次轮询失败不中断（silent 请求不会弹全局 toast）
        console.warn('轮询失败，继续重试:', pollErr.message)
      } finally {
        pollInFlight = false
      }
    }, pollMs)
  } catch {
    stopPolling()
    progress.value = 0
    progressText.value = ''
    generating.value = false
  }
}

// 保存草稿
const handleSaveDraft = async () => {
  try {
    if (generatedWorkId.value) {
      // 已自动保存 → 更新草稿
      await updateWork(generatedWorkId.value, {
        title: `创作_${Date.now()}`,
        imageUrl: generatedImage.value,
        prompt: positivePrompt.value,
        negativePrompt: negativePrompt.value,
        style: style.value,
        width: width.value,
        height: height.value,
        steps: steps.value,
        strength: strength.value,
        model: model.value,
        status: 'draft'
      })
      ElMessage.success('草稿已更新')
    } else {
      // 未保存 → 新建草稿
      const res = await createWork({
        title: `创作_${Date.now()}`,
        imageUrl: generatedImage.value,
        prompt: positivePrompt.value,
        negativePrompt: negativePrompt.value,
        style: style.value,
        width: width.value,
        height: height.value,
        steps: steps.value,
        strength: strength.value,
        model: model.value,
        status: 'draft'
      })
      generatedWorkId.value = res.data.id
      ElMessage.success('草稿保存成功')
    }
  } catch (error) {

    console.error('请求失败:', error)
  }
}

// 发布作品
const handlePublish = async () => {
  try {
    if (generatedWorkId.value) {
      // 自动保存的草稿 → 直接发布
      await updateWork(generatedWorkId.value, { status: 'published' })
    } else {
      // 未自动保存 → 先创建后发布
      const res = await createWork({
        title: `创作_${Date.now()}`,
        imageUrl: generatedImage.value,
        prompt: positivePrompt.value,
        negativePrompt: negativePrompt.value,
        style: style.value,
        width: width.value,
        height: height.value,
        steps: steps.value,
        strength: strength.value,
        model: model.value,
        status: 'published'
      })
      generatedWorkId.value = res.data.id
    }
    ElMessage.success('作品发布成功！已同步到作品广场')
  } catch (error) {

    console.error('请求失败:', error)
  }
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.create-page {
  height: 100%;
}

.create-layout {
  display: flex;
  height: calc(100vh - #{$navbar-height});
  gap: 0;
}

// 左侧参数面板
.params-panel {
  width: 340px;
  min-width: 340px;
  padding: 20px;
  overflow-y: auto;
  background: #fafbff;
  border-right: 1px solid $border-light;

  &::-webkit-scrollbar { width: 3px; }
  &::-webkit-scrollbar-thumb { background: #d0d4de; border-radius: 2px; }

  .panel-title {
    font-size: $font-size-lg;
    font-weight: 700;
    color: $text-primary;
    margin-bottom: 20px;
    display: flex;
    align-items: center;
    gap: 8px;
    padding-bottom: 12px;
    border-bottom: 2px solid $border-lighter;
  }
}

.param-group {
  margin-bottom: $spacing-md;

  .label-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;

    label {
      margin-bottom: 0;
    }
  }

  label {
    display: block;
    font-size: $font-size-sm;
    font-weight: 500;
    color: $text-regular;
    margin-bottom: $spacing-sm;

    .required {
      color: $danger-color;
    }
  }

  .size-inputs {
    display: flex;
    align-items: center;
    gap: $spacing-sm;

    .el-input-number {
      flex: 1;
    }

    .size-sep {
      color: $text-secondary;
      font-size: $font-size-lg;
    }
  }

  .template-chips {
    display: flex;
    flex-wrap: wrap;
    gap: $spacing-sm;

    .template-chip {
      cursor: pointer;
      transition: all $transition-fast;

      &:hover {
        transform: scale(1.05);
      }
    }
  }

  .hint {
    font-weight: 400;
    font-size: 11px;
    color: $text-placeholder;
  }

  .ref-image-area {
    border: 2px dashed $border-color;
    border-radius: 10px;
    overflow: hidden;
    transition: all $transition-normal;

    &:hover {
      border-color: $primary-light;
    }

    &.has-image {
      border-style: solid;
      border-color: $primary-color;
    }
  }

  .ref-upload {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    padding: 14px;
    cursor: pointer;
    color: $text-placeholder;
    transition: color $transition-fast;

    &:hover {
      color: $primary-color;
    }

    span {
      font-size: 12px;
    }
  }

  .ref-preview {
    position: relative;
    max-height: 140px;

    img {
      width: 100%;
      max-height: 140px;
      object-fit: contain;
      display: block;
      background: #f5f5f5;
    }

    .ref-mask {
      position: absolute;
      top: 0;
      right: 0;
      bottom: 0;
      left: 0;
      background: rgba(0, 0, 0, 0.3);
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 6px;
      opacity: 0;
      transition: opacity 0.2s;

      .ref-label {
        color: #fff;
        font-size: 12px;
      }
    }

    &:hover .ref-mask {
      opacity: 1;
    }
  }
}

// 中间画布面板
.canvas-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: $bg-color;
  padding: $spacing-lg;
}

.canvas-area {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #fafbff, #f8f9ff);
  border-radius: 16px;
  border: 2px dashed #d0d5e8;
  min-height: 400px;
  position: relative;
  overflow: hidden;
  transition: all $transition-normal;

  &.has-image {
    border-style: solid;
    border-color: transparent;
    background: $bg-white;
    box-shadow: $shadow-lg;
  }
}

.empty-canvas {
  text-align: center;
  color: $text-placeholder;

  p {
    margin-top: $spacing-md;
    font-size: $font-size-md;
  }
}

.generating-state {
  text-align: center;
  width: 100%;
  max-width: 400px;

  .progress-bar {
    width: 100%;
    height: 4px;
    background: $border-lighter;
    border-radius: 2px;
    overflow: hidden;
    margin-top: $spacing-md;

    .progress-fill {
      height: 100%;
      background: linear-gradient(90deg, $primary-color, #6366f1);
      border-radius: 2px;
      transition: width 0.3s ease;
    }
  }
}

.result-image {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;

  img {
    max-width: 100%;
    max-height: 100%;
    object-fit: contain;
    border-radius: $border-radius-sm;
    cursor: pointer;
  }

  .image-actions {
    position: absolute;
    top: $spacing-md;
    right: $spacing-md;
  }
}

// 底部操作按钮
.canvas-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  padding-top: 20px;

  .action-btn {
    min-width: 180px;
    font-size: 16px;
    font-weight: 700;
    letter-spacing: 2px;
    height: 48px;
    border-radius: 24px;
    background: linear-gradient(135deg, #4361ee, #6366f1);
    box-shadow: 0 4px 20px rgba(67, 97, 238, 0.3);
    border: none;

    &:hover {
      box-shadow: 0 6px 28px rgba(67, 97, 238, 0.45);
      transform: translateY(-2px);
    }
  }
}
</style>
