<template>
  <div class="video-create-page">
    <div class="video-create-layout">
      <!-- 左侧：视频参数配置区 -->
      <aside class="params-panel">
        <h3 class="panel-title">
          <el-icon><Setting /></el-icon> 视频参数配置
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
            placeholder="描述你想要生成的视频内容，例如：海边日落、镜头缓缓推进、金色光线、电影质感"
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
            placeholder="描述你不想出现的内容，例如：模糊、低画质、画面抖动、人物变形"
            maxlength="500"
            show-word-limit
          />
        </div>

        <!-- 首帧参考图 -->
        <div class="param-group">
          <label>首帧参考图 <span class="hint">（可选，上传后AI以此图为基础生成视频）</span></label>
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
              <img :src="referenceImage" alt="首帧参考图" />
              <div class="ref-mask">
                <el-button size="small" :icon="RefreshLeft" circle @click="clearRefImage" />
                <span class="ref-label">首帧图</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 画幅比例 -->
        <div class="param-group">
          <label>画幅比例</label>
          <el-select v-model="aspectRatio" style="width: 100%">
            <el-option label="16:9 横屏" value="16:9" />
            <el-option label="9:16 竖屏" value="9:16" />
            <el-option label="1:1 方形" value="1:1" />
            <el-option label="4:3 标准" value="4:3" />
          </el-select>
        </div>

        <!-- 视频时长 -->
        <div class="param-group">
          <label>视频时长</label>
          <el-select v-model="duration" style="width: 100%">
            <el-option label="5 秒" :value="5" />
            <el-option label="10 秒" :value="10" />
          </el-select>
        </div>

        <!-- 分辨率 -->
        <div class="param-group">
          <label>分辨率</label>
          <el-select v-model="resolution" style="width: 100%">
            <el-option label="720P" value="720p" />
            <el-option label="1080P" value="1080p" />
          </el-select>
        </div>

        <!-- 运动强度 -->
        <div class="param-group">
          <label>运动强度: {{ motionStrength }}</label>
          <el-slider v-model="motionStrength" :min="1" :max="10" :step="1" show-stops />
        </div>

        <!-- 视频模型 -->
        <div class="param-group">
          <label>AI模型</label>
          <el-select v-model="model" style="width: 100%">
            <el-option label="可灵 Kling" value="kling" />
            <el-option label="即梦 Seedance" value="seedance" />
            <el-option label="海螺 Hailuo" value="hailuo" />
          </el-select>
        </div>
      </aside>

      <!-- 中间：视频预览区 -->
      <section class="preview-panel">
        <div class="video-area" :class="{ 'has-video': generatedVideo }">
          <!-- 空白预览 -->
          <div v-if="!generatedVideo && !generating" class="empty-video">
            <el-icon :size="64" color="#c0c4cc"><VideoCamera /></el-icon>
            <p>在左侧配置参数后，点击下方按钮开始生成视频</p>
          </div>

          <!-- 生成中 -->
          <div v-if="generating" class="generating-state">
            <LoadingSpinner :text="progressText || 'AI正在生成视频...'" />
            <div class="progress-bar">
              <div class="progress-fill" :style="{ width: progress + '%' }"></div>
            </div>
          </div>

          <!-- 生成结果 -->
          <div v-if="generatedVideo && !generating" class="result-video">
            <video :src="generatedVideo" controls playsinline />
          </div>
        </div>

        <!-- 底部操作按钮 -->
        <div class="video-actions">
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
            v-if="generatedVideo"
            type="primary"
            size="large"
            :icon="FolderAdd"
            @click="handleSaveDraft"
            class="action-btn"
          >
            保存到草稿
          </el-button>
          <el-button
            v-if="generatedVideo"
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
  </div>
</template>

<script>
export default { name: 'VideoCreateView' }
</script>

<script setup>
import { ref, onDeactivated, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { generateVideo, getVideoTaskStatus } from '@/api/video'
import { optimizePrompt } from '@/api/prompt'
import {
  Setting, VideoCamera, Cpu, FolderAdd, Promotion, Plus, RefreshLeft, MagicStick
} from '@element-plus/icons-vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'

// ===== 参数状态 =====
const positivePrompt = ref('')
const negativePrompt = ref('')
const optimizingPrompt = ref(false)
const referenceImage = ref('')
const aspectRatio = ref('16:9')
const duration = ref(5)
const resolution = ref('720p')
const motionStrength = ref(5)
const model = ref('kling')

// ===== 生成状态 =====
const generating = ref(false)
const generatedVideo = ref('')
const progress = ref(0)
const progressText = ref('')

// ===== 首帧图上传 =====
const fileInput = ref(null)
const triggerUpload = () => fileInput.value?.click()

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
  reader.onload = (ev) => { referenceImage.value = ev.target.result }
  reader.onerror = () => ElMessage.error('参考图片读取失败')
  reader.readAsDataURL(file)
  e.target.value = ''
}

const clearRefImage = () => { referenceImage.value = '' }

// ===== 优化提示词 =====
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

// ===== 轮询控制 =====
let pollTimer = null
let pollInFlight = false
let pollDeadline = 0
const POLL_MAX_DURATION = 15 * 60 * 1000  // 视频生成较慢，最长轮询 15 分钟

const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

onDeactivated(stopPolling)
onUnmounted(stopPolling)

// ===== 开始生成（异步任务+轮询模式，与图片创作一致） =====
const handleGenerate = async () => {
  if (!positivePrompt.value.trim()) {
    ElMessage.warning('请先填写正向提示词')
    return
  }

  generating.value = true
  generatedVideo.value = ''
  progress.value = 0
  progressText.value = '正在提交生成任务...'
  stopPolling()

  try {
    const createRes = await generateVideo({
      prompt: positivePrompt.value,
      negativePrompt: negativePrompt.value,
      image: referenceImage.value || undefined,
      aspectRatio: aspectRatio.value,
      duration: duration.value,
      resolution: resolution.value,
      motionStrength: motionStrength.value,
      model: model.value
    })
    const taskId = createRes.data.taskId
    const pollMs = (createRes.data.pollInterval || 3) * 1000
    progress.value = 5
    progressText.value = '任务已提交，正在排队...'
    ElMessage.info('任务已提交，AI正在生成视频中...')

    pollInFlight = false
    pollDeadline = Date.now() + POLL_MAX_DURATION
    pollTimer = setInterval(async () => {
      if (pollInFlight) return
      if (Date.now() > pollDeadline) {
        stopPolling()
        generating.value = false
        progressText.value = ''
        ElMessage.warning('生成超时，请稍后到我的作品查看')
        return
      }

      pollInFlight = true
      try {
        const statusRes = await getVideoTaskStatus(taskId)
        const task = statusRes.data
        if (task.progress) progress.value = task.progress

        if (task.status === 'completed') {
          stopPolling()
          const result = task.result || {}
          generatedVideo.value = result.videoUrl || ''
          progress.value = 100
          progressText.value = ''
          generating.value = false
          ElMessage.success(`生成完成！耗时 ${result.generateTime || '未知'}`)
        } else if (task.status === 'failed') {
          stopPolling()
          progress.value = 0
          progressText.value = ''
          generating.value = false
          ElMessage.error(`生成失败: ${task.error || '未知原因'}`)
        } else if (task.status === 'processing') {
          progressText.value = 'AI正在生成视频...'
        }
      } catch (pollErr) {
        console.warn('轮询失败，继续重试:', pollErr.message)
      } finally {
        pollInFlight = false
      }
    }, pollMs)
  } catch (error) {
    stopPolling()
    progress.value = 0
    progressText.value = ''
    generating.value = false
    // 后端视频接口尚未就绪时给出明确提示
    if (!error.response || error.response.status === 404) {
      ElMessage.warning('AI视频生成服务正在接入中，敬请期待')
    }
  }
}

// ===== 保存草稿 / 发布（待后端视频作品接口就绪） =====
const handleSaveDraft = () => {
  ElMessage.info('视频作品保存功能正在接入中')
}

const handlePublish = () => {
  ElMessage.info('视频作品发布功能正在接入中')
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.video-create-page {
  height: 100%;
}

.video-create-layout {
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

    &:hover { border-color: $primary-light; }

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

    &:hover { color: $primary-color; }
    span { font-size: 12px; }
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
      inset: 0;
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

    &:hover .ref-mask { opacity: 1; }
  }
}

// 中间预览面板
.preview-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: $bg-color;
  padding: $spacing-lg;
}

.video-area {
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

  &.has-video {
    border-style: solid;
    border-color: transparent;
    background: #000;
    box-shadow: $shadow-lg;
  }
}

.empty-video {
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

.result-video {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;

  video {
    max-width: 100%;
    max-height: 100%;
    border-radius: $border-radius-sm;
  }
}

// 底部操作按钮
.video-actions {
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
