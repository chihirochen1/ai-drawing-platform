<template>
  <el-dialog
    :model-value="visible"
    title="安全验证"
    width="340px"
    :close-on-click-modal="false"
    :show-close="false"
    @update:model-value="$emit('update:visible', $event)"
  >
    <div class="captcha-wrap">
      <div class="captcha-image" :style="{ height: imgHeight + 'px' }">
        <img v-if="bgImage" :src="bgImage" class="bg" draggable="false" />
        <div class="loading" v-else>加载中...</div>
        <img
          v-if="sliderImage"
          :src="sliderImage"
          class="slider-block"
          :style="{ left: blockX + 'px', top: sliderY + 'px' }"
          draggable="false"
        />
        <div class="tip">拖动滑块完成拼图</div>
      </div>

      <div
        class="captcha-track"
        @pointerdown="onPointerDown"
        @pointermove="onPointerMove"
        @pointerup="onPointerUp"
        @pointercancel="onPointerUp"
      >
        <div class="track-fill" :style="{ width: (blockX + 42) + 'px' }"></div>
        <div class="track-handle" :style="{ left: blockX + 'px' }">
          <el-icon><ArrowRight /></el-icon>
        </div>
        <span class="track-text">{{ dragging ? '' : '请按住滑块拖动' }}</span>
      </div>

      <div class="actions">
        <el-button link @click="refresh">换一张</el-button>
        <el-button link @click="$emit('update:visible', false)">取消</el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ArrowRight } from '@element-plus/icons-vue'
import { getSliderCaptcha } from '@/api/auth'

const props = defineProps({ visible: Boolean })
const emit = defineEmits(['update:visible', 'success'])

const imgHeight = 150
const maxMove = 300 - 42 - 20   // 与后端 X_MAX 对齐

const token = ref('')
const bgImage = ref('')
const sliderImage = ref('')
const sliderY = ref(0)
const blockX = ref(0)
const dragging = ref(false)

let startX = 0
let startY = 0
let trail = []

const load = async () => {
  try {
    const res = await getSliderCaptcha()
    const data = res.data
    token.value = data.token
    bgImage.value = data.bgImage
    sliderImage.value = data.sliderImage
    sliderY.value = data.sliderY
    blockX.value = 0
    trail = []
  } catch {
    // 错误已在拦截器中处理
  }
}

const refresh = () => load()

watch(() => props.visible, (val) => {
  if (val) load()
})

const onPointerDown = (e) => {
  if (!token.value) return
  dragging.value = true
  startX = e.clientX
  startY = e.clientY
  trail = [[0, 0, Date.now()]]
  e.currentTarget.setPointerCapture?.(e.pointerId)
}

const onPointerMove = (e) => {
  if (!dragging.value) return
  const dx = Math.max(0, Math.min(maxMove, e.clientX - startX))
  const dy = e.clientY - startY
  blockX.value = dx
  trail.push([dx, dy, Date.now()])
}

const onPointerUp = () => {
  if (!dragging.value) return
  dragging.value = false
  // 轨迹点不足时直接失败，让用户重试
  if (trail.length < 6) {
    emit('update:visible', false)
    return
  }
  emit('success', { captchaToken: token.value, trail })
}
</script>

<style lang="scss" scoped>
.captcha-wrap {
  user-select: none;
}

.captcha-image {
  position: relative;
  width: 300px;
  overflow: hidden;
  border-radius: 8px;

  .bg {
    display: block;
    width: 300px;
    height: 150px;
  }

  .slider-block {
    position: absolute;
    width: 42px;
    height: 42px;
    pointer-events: none;
  }

  .loading {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 100%;
    color: #999;
    font-size: 13px;
  }

  .tip {
    position: absolute;
    left: 8px;
    bottom: 6px;
    color: #fff;
    font-size: 12px;
    text-shadow: 0 1px 3px rgba(0, 0, 0, 0.7);
  }
}

.captcha-track {
  position: relative;
  width: 300px;
  height: 42px;
  margin-top: 12px;
  border-radius: 21px;
  background: #f0f2f5;
  touch-action: none;
  overflow: hidden;

  .track-fill {
    position: absolute;
    left: 0;
    top: 0;
    height: 100%;
    background: rgba(16, 185, 129, 0.25);
  }

  .track-handle {
    position: absolute;
    top: 0;
    left: 0;
    width: 42px;
    height: 42px;
    border-radius: 50%;
    background: #10b981;
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: grab;
    z-index: 2;
  }

  .track-text {
    position: absolute;
    left: 50px;
    top: 0;
    line-height: 42px;
    font-size: 13px;
    color: #999;
    pointer-events: none;
  }
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}
</style>
