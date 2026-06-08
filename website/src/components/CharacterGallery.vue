<script setup>
import { useScrollReveal } from '../composables/useScrollReveal'
import { useI18n } from '../composables/useI18n'
useScrollReveal()
const { t } = useI18n()

const characters = [
  { gif: '/animations/reaper/idle.gif', gifHappy: '/animations/reaper/happy.gif', color: '#6b7280', glow: 'rgba(107,114,128,0.2)' },
  { gif: '/animations/gremlin/idle.gif', gifHappy: '/animations/gremlin/happy.gif', color: '#10b981', glow: 'rgba(16,185,129,0.2)' },
  { gif: '/animations/pink/idle.gif', gifHappy: '/animations/pink/love.gif', color: '#ec4899', glow: 'rgba(236,72,153,0.2)' }
]

const live2dChars = [
  { color: '#f59e0b', glow: 'rgba(245,158,11,0.15)' },
  { color: '#06b6d4', glow: 'rgba(6,182,212,0.15)' },
  { color: '#3b82f6', glow: 'rgba(59,130,246,0.15)' },
  { color: '#6b7280', glow: 'rgba(107,114,128,0.15)' }
]
</script>

<template>
  <section id="characters" class="gallery">
    <div class="container">
      <h2 class="section-title reveal">{{ t.petLibrary.title }}</h2>
      <p class="section-subtitle reveal">{{ t.petLibrary.subtitle }}</p>

      <div class="char-grid reveal">
        <div
          v-for="(char, i) in characters"
          :key="i"
          class="char-card"
          :style="{ '--glow': char.glow, '--accent': char.color }"
        >
          <div class="char-visual">
            <img :src="char.gif" :alt="t.petLibrary.originalPets[i].name" class="char-gif default">
            <img :src="char.gifHappy" :alt="t.petLibrary.originalPets[i].name" class="char-gif hover">
          </div>
          <h3 class="char-name">{{ t.petLibrary.originalPets[i].name }}</h3>
          <span class="char-tag">{{ t.petLibrary.originalPets[i].tag }}</span>
          <p class="char-desc">{{ t.petLibrary.originalPets[i].desc }}</p>
        </div>
      </div>

      <div class="live2d-section reveal">
        <div class="live2d-header">
          <span class="live2d-badge">Live2D</span>
          <a href="https://www.live2d.com/" target="_blank" rel="noopener" class="live2d-link">{{ t.petLibrary.live2dLink }}</a>
        </div>
        <div class="live2d-grid">
          <div
            v-for="(char, i) in live2dChars"
            :key="i"
            class="live2d-card"
            :style="{ '--glow': char.glow, '--accent': char.color }"
          >
            <div class="live2d-avatar"></div>
            <h4 class="live2d-name">{{ t.petLibrary.live2dPets[i].name }}</h4>
            <span class="live2d-tag">{{ t.petLibrary.live2dPets[i].tag }}</span>
          </div>
        </div>
        <p class="expand-note">{{ t.petLibrary.expandNote }}</p>
      </div>
    </div>
  </section>
</template>

<style scoped>
.gallery {
  padding: var(--spacing-section) 0;
}

.char-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
  margin-top: var(--spacing-inner);
}

.char-card {
  position: relative;
  padding: 40px 24px 32px;
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  text-align: center;
  transition: all 0.4s var(--ease-out);
  overflow: hidden;
}

.char-card::before {
  content: '';
  position: absolute;
  top: -50%;
  left: 50%;
  transform: translateX(-50%);
  width: 200px;
  height: 200px;
  background: var(--glow);
  border-radius: 50%;
  filter: blur(60px);
  opacity: 0;
  transition: opacity 0.4s;
}

.char-card:hover {
  border-color: var(--accent);
  transform: translateY(-8px);
}

.char-card:hover::before {
  opacity: 1;
}

.char-visual {
  position: relative;
  width: 150px;
  height: 150px;
  margin: 0 auto 20px;
}

.char-gif {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: contain;
  transition: opacity 0.3s;
}

.char-gif.hover { opacity: 0; }
.char-card:hover .char-gif.default { opacity: 0; }
.char-card:hover .char-gif.hover { opacity: 1; }

.char-name {
  font-size: 20px;
  font-weight: 600;
  position: relative;
}

.char-tag {
  display: inline-block;
  margin-top: 8px;
  padding: 4px 12px;
  font-size: 12px;
  color: var(--accent);
  background: rgba(255, 255, 255, 0.04);
  border-radius: 20px;
  position: relative;
}

.char-desc {
  margin-top: 12px;
  font-size: 14px;
  color: var(--color-text-secondary);
  line-height: 1.5;
  position: relative;
}

.live2d-section {
  margin-top: 80px;
}

.live2d-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
}

.live2d-badge {
  padding: 6px 14px;
  background: rgba(99, 102, 241, 0.1);
  color: var(--color-accent);
  font-size: 13px;
  font-weight: 600;
  border-radius: 20px;
}

.live2d-link {
  font-size: 14px;
  color: var(--color-accent);
  opacity: 0.8;
  transition: opacity 0.2s;
}

.live2d-link:hover { opacity: 1; }

.live2d-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.live2d-card {
  padding: 24px 16px;
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  text-align: center;
  transition: all 0.3s var(--ease-out);
}

.live2d-card:hover {
  border-color: var(--accent);
  transform: translateY(-4px);
}

.live2d-avatar {
  width: 60px;
  height: 60px;
  margin: 0 auto 12px;
  background: var(--glow);
  border-radius: 50%;
}

.live2d-name {
  font-size: 15px;
  font-weight: 600;
}

.live2d-tag {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.expand-note {
  margin-top: 20px;
  text-align: center;
  font-size: 14px;
  color: var(--color-text-secondary);
  opacity: 0.7;
}

@media (max-width: 768px) {
  .char-grid { grid-template-columns: 1fr; }
  .live2d-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
