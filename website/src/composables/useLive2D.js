import { ref, onMounted, onUnmounted } from 'vue'
import { Live2DRenderer } from '../components/Live2DRenderer.js'

export function useLive2D(canvasRef) {
  const renderer = ref(null)
  const loaded = ref(false)
  let blinkTimer = null

  async function init(modelPath) {
    if (!canvasRef.value) return
    const r = new Live2DRenderer(canvasRef.value)
    await r.load(modelPath)
    r.start()
    renderer.value = r
    loaded.value = true
    startBlinking()
  }

  function startBlinking() {
    const blink = () => {
      if (!renderer.value) return
      renderer.value.setParam('eye_l', 0.1)
      renderer.value.setParam('eye_r', 0.1)
      setTimeout(() => {
        if (!renderer.value) return
        renderer.value.setParam('eye_l', 1)
        renderer.value.setParam('eye_r', 1)
      }, 150)
      blinkTimer = setTimeout(blink, 3000 + Math.random() * 4000)
    }
    blinkTimer = setTimeout(blink, 2000)
  }

  function lookAt(x, y, containerRect) {
    if (!renderer.value) return
    const cx = containerRect.left + containerRect.width / 2
    const cy = containerRect.top + containerRect.height / 2
    const dx = (x - cx) / (containerRect.width / 2)
    const dy = (y - cy) / (containerRect.height / 2)
    renderer.value.setParam('head_z', Math.max(-1, Math.min(1, dx * 0.6)))
    renderer.value.setParam('head_y', Math.max(-1, Math.min(1, dy * 0.3)))
  }

  function triggerReaction() {
    if (!renderer.value) return
    renderer.value.setParam('smile', 1)
    setTimeout(() => {
      if (renderer.value) renderer.value.setParam('smile', 0)
    }, 2000)
  }

  onUnmounted(() => {
    if (renderer.value) renderer.value.stop()
    if (blinkTimer) clearTimeout(blinkTimer)
  })

  return { init, loaded, lookAt, triggerReaction, renderer }
}
