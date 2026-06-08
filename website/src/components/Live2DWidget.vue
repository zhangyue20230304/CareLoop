<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useI18n } from '../composables/useI18n'

const { t } = useI18n()
const containerRef = ref(null)
const iframeRef = ref(null)
const bubble = ref('')
const showBubble = ref(false)
const isDragging = ref(false)
const position = ref({ x: 0, y: 0 })
const loaded = ref(false)
let dragOffset = { x: 0, y: 0 }
let idleTimer = null
let hasGreeted = false

function showMessage(text, duration = 4000) {
  bubble.value = text
  showBubble.value = true
  setTimeout(() => { showBubble.value = false }, duration)
}

function randomFrom(arr) {
  return arr[Math.floor(Math.random() * arr.length)]
}

function resetIdleTimer() {
  if (idleTimer) clearTimeout(idleTimer)
  idleTimer = setTimeout(() => {
    showMessage(randomFrom(t.value.widget.idleLines))
  }, 30000)
}

function callModel(fn, ...args) {
  try {
    const win = iframeRef.value?.contentWindow
    if (win && win[fn]) win[fn](...args)
  } catch (e) {}
}

function onMouseMove(e) {
  if (isDragging.value) {
    position.value = {
      x: e.clientX - dragOffset.x,
      y: e.clientY - dragOffset.y
    }
    return
  }
  if (containerRef.value && loaded.value) {
    const rect = containerRef.value.getBoundingClientRect()
    const cx = rect.left + rect.width / 2
    const cy = rect.top + rect.height / 2
    const dx = (e.clientX - cx) / (window.innerWidth / 2)
    const dy = (e.clientY - cy) / (window.innerHeight / 2)
    callModel('setHeadAngleX', Math.max(-1, Math.min(1, dx)))
    callModel('setHeadAngleY', Math.max(-1, Math.min(1, -dy * 0.5)))
  }
  resetIdleTimer()
}

function onWidgetClick() {
  callModel('setSmile', 1)
  setTimeout(() => callModel('setSmile', 0), 2000)
  showMessage(randomFrom(t.value.widget.clickLines))
  resetIdleTimer()
}

function onDragStart(e) {
  isDragging.value = true
  const rect = containerRef.value.getBoundingClientRect()
  dragOffset = { x: e.clientX - rect.left, y: e.clientY - rect.top }
  e.preventDefault()
}

function onDragEnd() {
  isDragging.value = false
}

function onIframeLoad() {
  setTimeout(() => { loaded.value = true }, 1500)
}

onMounted(() => {
  window.addEventListener('mousemove', onMouseMove)
  window.addEventListener('mouseup', onDragEnd)

  setTimeout(() => {
    if (!hasGreeted) {
      hasGreeted = true
      showMessage(randomFrom(t.value.widget.greetings), 5000)
    }
  }, 3000)

  resetIdleTimer()
})

onUnmounted(() => {
  window.removeEventListener('mousemove', onMouseMove)
  window.removeEventListener('mouseup', onDragEnd)
  if (idleTimer) clearTimeout(idleTimer)
})
</script>

<template>
  <div
    ref="containerRef"
    class="live2d-widget"
    :style="position.x ? { left: position.x + 'px', top: position.y + 'px', right: 'auto', bottom: 'auto' } : {}"
  >
    <div class="bubble" :class="{ visible: showBubble }">
      {{ bubble }}
    </div>
    <div class="iframe-wrapper" @click="onWidgetClick" @mousedown="onDragStart">
      <iframe
        ref="iframeRef"
        src="/live2d/index.html"
        class="live2d-frame"
        @load="onIframeLoad"
      ></iframe>
    </div>
  </div>
</template>

<style scoped>
.live2d-widget {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 999;
  user-select: none;
}

.iframe-wrapper {
  width: 200px;
  height: 200px;
  cursor: pointer;
  border-radius: 16px;
  overflow: hidden;
  transition: transform 0.2s;
}

.iframe-wrapper:hover {
  transform: scale(1.05);
}

.live2d-frame {
  width: 300px;
  height: 300px;
  border: none;
  background: transparent;
  pointer-events: none;
  transform: scale(0.667);
  transform-origin: top left;
}

.bubble {
  position: absolute;
  bottom: 100%;
  right: 0;
  margin-bottom: 8px;
  padding: 12px 16px;
  background: white;
  border-radius: 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  font-size: 14px;
  color: var(--color-text);
  white-space: nowrap;
  opacity: 0;
  transform: translateY(10px);
  transition: opacity 0.3s, transform 0.3s;
  pointer-events: none;
}

.bubble.visible {
  opacity: 1;
  transform: translateY(0);
}

@media (max-width: 768px) {
  .live2d-widget {
    right: 12px;
    bottom: 12px;
  }

  .iframe-wrapper {
    width: 140px;
    height: 140px;
  }

  .live2d-frame {
    transform: scale(0.467);
  }

  .bubble {
    font-size: 12px;
    padding: 8px 12px;
  }
}
</style>
