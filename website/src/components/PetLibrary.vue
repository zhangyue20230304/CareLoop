<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useScrollReveal } from '../composables/useScrollReveal'
import { useI18n } from '../composables/useI18n'
import { Live2DRenderer } from './Live2DRenderer.js'
useScrollReveal()

const { t } = useI18n()

const petGifs = ['/animations/reaper/idle.gif', '/animations/gremlin/idle.gif', '/animations/pink/idle.gif']
const petColors = ['#374151', '#7c3aed', '#ec4899']

const live2dColors = ['#f59e0b', '#06b6d4', '#3b82f6', '#6b7280']
const live2dModels = ['/models/pio/model.json', '/models/shizuku/model.json', '/models/bilibili22/model.json', '/models/reaper/model.json']

const canvasRefs = ref([])
const renderers = ref([])

function setCanvasRef(el, index) {
  if (el) canvasRefs.value[index] = el
}

function onCardHover(index) {
  const r = renderers.value[index]
  if (r) {
    r.setParam('smile', 1)
    r.setParam('eye_l', 0.6)
    r.setParam('eye_r', 0.6)
  }
}

function onCardLeave(index) {
  const r = renderers.value[index]
  if (r) {
    r.setParam('smile', 0)
    r.setParam('eye_l', 1)
    r.setParam('eye_r', 1)
  }
}

onMounted(async () => {
  for (let i = 0; i < live2dModels.length; i++) {
    const canvas = canvasRefs.value[i]
    if (!canvas) continue
    try {
      const renderer = new Live2DRenderer(canvas)
      await renderer.load(live2dModels[i])
      renderer.start()
      renderers.value[i] = renderer
    } catch (e) {
      console.warn('Model load failed:', live2dModels[i], e)
    }
  }
})

onUnmounted(() => {
  renderers.value.forEach(r => { if (r) r.stop() })
})
</script>

<template>
  <section id="characters" class="pet-library">
    <div class="container">
      <h2 class="section-title reveal">{{ t.petLibrary.title }}</h2>
      <p class="section-subtitle reveal">{{ t.petLibrary.subtitle }}</p>

      <div class="library-group reveal">
        <div class="group-header">
          <span class="group-badge original">{{ t.petLibrary.originalBadge }}</span>
          <p class="group-desc">{{ t.petLibrary.originalDesc }}</p>
        </div>
        <div class="pets-grid original-grid">
          <div v-for="(pet, i) in t.petLibrary.originalPets" :key="pet.name" class="pet-card">
            <div class="pet-preview" :style="{ background: petColors[i] + '08' }">
              <img :src="petGifs[i]" :alt="pet.name" class="pet-gif">
            </div>
            <div class="pet-info">
              <h3 class="pet-name">{{ pet.name }}</h3>
              <span class="pet-tag" :style="{ color: petColors[i], background: petColors[i] + '15' }">{{ pet.tag }}</span>
              <p class="pet-desc">{{ pet.desc }}</p>
            </div>
          </div>
        </div>
      </div>

      <div class="library-group reveal">
        <div class="group-header">
          <div class="group-header-row">
            <span class="group-badge live2d">{{ t.petLibrary.live2dBadge }}</span>
            <a href="https://www.live2d.com/" target="_blank" rel="noopener" class="live2d-link">
              {{ t.petLibrary.live2dLink }}
            </a>
          </div>
          <p class="group-desc">
            <a href="https://www.live2d.com/cubism/" target="_blank" rel="noopener" class="inline-link">Live2D Cubism</a> · {{ t.petLibrary.live2dDesc }}
          </p>
        </div>
        <div class="pets-grid live2d-grid">
          <div
            v-for="(pet, index) in t.petLibrary.live2dPets"
            :key="pet.name"
            class="pet-card"
            @mouseenter="onCardHover(index)"
            @mouseleave="onCardLeave(index)"
          >
            <div class="pet-preview live2d-preview" :style="{ background: live2dColors[index] + '06' }">
              <canvas
                :ref="(el) => setCanvasRef(el, index)"
                class="live2d-canvas"
              ></canvas>
            </div>
            <div class="pet-info">
              <h3 class="pet-name">{{ pet.name }}</h3>
              <span class="pet-tag" :style="{ color: live2dColors[index], background: live2dColors[index] + '12' }">{{ pet.tag }}</span>
              <p class="pet-desc">{{ pet.desc }}</p>
              <span class="live2d-badge">Live2D</span>
            </div>
          </div>
        </div>
        <div class="expand-section">
          <p class="expand-note">{{ t.petLibrary.expandNote }}</p>
          <p class="expand-hint">
            <a href="https://booth.pm/ja/search/Live2D" target="_blank" rel="noopener" class="inline-link">BOOTH</a> ·
            <a href="https://nizima.com/" target="_blank" rel="noopener" class="inline-link">nizima</a>
          </p>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.pet-library {
  padding: var(--spacing-section) 0;
}

.section-title {
  font-size: 40px;
  font-weight: 700;
  text-align: center;
  letter-spacing: -0.02em;
}

.section-subtitle {
  margin-top: 12px;
  font-size: 18px;
  color: var(--color-text-secondary);
  text-align: center;
}

.library-group {
  margin-top: 56px;
}

.group-header {
  margin-bottom: 24px;
}

.group-header-row {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.live2d-link {
  font-size: 14px;
  color: var(--color-accent);
  font-weight: 500;
  transition: opacity 0.2s;
}

.live2d-link:hover {
  opacity: 0.7;
}

.inline-link {
  color: var(--color-accent);
  text-decoration: underline;
  text-underline-offset: 2px;
}

.group-badge {
  display: inline-block;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 600;
}

.group-badge.original {
  background: #fef3c7;
  color: #92400e;
}

.group-badge.live2d {
  background: #dbeafe;
  color: #1e40af;
}

.group-desc {
  margin-top: 8px;
  font-size: 15px;
  color: var(--color-text-secondary);
  line-height: 1.6;
}

.pets-grid {
  display: grid;
  gap: 20px;
}

.original-grid {
  grid-template-columns: repeat(3, 1fr);
}

.live2d-grid {
  grid-template-columns: repeat(4, 1fr);
}

.pet-card {
  background: var(--color-card);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border);
  overflow: hidden;
  transition: transform 0.3s, box-shadow 0.3s;
}

.pet-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.08);
}

.pet-preview {
  height: 180px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.live2d-preview {
  height: 160px;
}

.pet-gif {
  width: 120px;
  height: 120px;
  object-fit: contain;
}

.live2d-canvas {
  width: 140px;
  height: 140px;
  image-rendering: auto;
}

.pet-info {
  padding: 20px;
  position: relative;
}

.pet-name {
  font-size: 18px;
  font-weight: 600;
}

.pet-tag {
  display: inline-block;
  margin-top: 6px;
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.pet-desc {
  margin-top: 10px;
  font-size: 14px;
  color: var(--color-text-secondary);
  line-height: 1.5;
}

.live2d-badge {
  position: absolute;
  top: 16px;
  right: 16px;
  padding: 2px 8px;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  font-size: 10px;
  font-weight: 600;
  border-radius: 4px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.expand-section {
  margin-top: 24px;
  text-align: center;
}

.expand-note {
  font-size: 15px;
  color: var(--color-text-secondary);
  font-weight: 500;
}

.expand-hint {
  margin-top: 6px;
  font-size: 13px;
  color: var(--color-text-secondary);
  opacity: 0.8;
}

@media (max-width: 768px) {
  .section-title {
    font-size: 28px;
  }

  .original-grid {
    grid-template-columns: 1fr;
  }

  .live2d-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .pet-preview {
    height: 140px;
  }

  .live2d-preview {
    height: 120px;
  }

  .live2d-canvas {
    width: 100px;
    height: 100px;
  }
}
</style>
