<script setup>
import { ref } from 'vue'
import { useScrollReveal } from '../composables/useScrollReveal'
import { useI18n } from '../composables/useI18n'
useScrollReveal()

const { t } = useI18n()
const activeTab = ref(0)

const tabGifs = ['/animations/idle.gif', '/animations/happy.gif', '/animations/love.gif', '/animations/eat.gif']
</script>

<template>
  <section id="features" class="features">
    <div class="container">
      <h2 class="section-title reveal">{{ t.features.title }}</h2>
      <div class="tab-bar reveal">
        <button
          v-for="(tab, i) in t.features.tabs"
          :key="i"
          class="tab-btn"
          :class="{ active: activeTab === i }"
          @click="activeTab = i"
        >
          <span class="tab-icon">{{ tab.icon }}</span>
          <span class="tab-label">{{ tab.label }}</span>
        </button>
      </div>
      <div class="tab-content reveal">
        <transition name="fade" mode="out-in">
          <div :key="activeTab" class="tab-panel">
            <div class="panel-text">
              <h3 class="panel-hero">{{ t.features.tabs[activeTab].hero }}</h3>
              <div class="feature-list">
                <div v-for="(f, i) in t.features.tabs[activeTab].features" :key="i" class="feature-item">
                  <div class="feature-dot"></div>
                  <div>
                    <h4 class="feature-title">{{ f.title }}</h4>
                    <p class="feature-desc">{{ f.desc }}</p>
                  </div>
                </div>
              </div>
            </div>
            <div class="panel-visual">
              <div class="visual-frame">
                <img :src="tabGifs[activeTab]" :alt="t.features.tabs[activeTab].label" class="visual-gif">
              </div>
            </div>
          </div>
        </transition>
      </div>
    </div>
  </section>
</template>

<style scoped>
.features {
  padding: var(--spacing-section) 0;
  background: var(--color-bg-alt);
}

.section-title {
  font-size: 40px;
  font-weight: 700;
  text-align: center;
  letter-spacing: -0.02em;
}

.tab-bar {
  display: flex;
  justify-content: center;
  gap: 8px;
  margin-top: 48px;
  flex-wrap: wrap;
}

.tab-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 24px;
  border-radius: 28px;
  font-size: 15px;
  font-weight: 500;
  color: var(--color-text-secondary);
  background: var(--color-card);
  border: 1px solid var(--color-border);
  transition: all 0.25s;
}

.tab-btn:hover {
  border-color: var(--color-accent);
  color: var(--color-accent);
}

.tab-btn.active {
  background: var(--color-accent);
  color: #fff;
  border-color: var(--color-accent);
}

.tab-icon { font-size: 18px; }

.tab-content { margin-top: 48px; }

.tab-panel {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 64px;
  align-items: center;
}

.panel-hero {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 32px;
  line-height: 1.3;
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.feature-item {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

.feature-dot {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-accent);
  margin-top: 8px;
}

.feature-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 4px;
}

.feature-desc {
  font-size: 14px;
  color: var(--color-text-secondary);
  line-height: 1.5;
}

.panel-visual { display: flex; justify-content: center; }

.visual-frame {
  width: 280px;
  height: 280px;
  background: var(--color-card);
  border-radius: var(--radius-xl);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.06);
}

.visual-gif { width: 180px; height: 180px; object-fit: contain; }

.fade-enter-active, .fade-leave-active { transition: opacity 0.3s ease; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

@media (max-width: 768px) {
  .section-title { font-size: 28px; }
  .tab-btn { padding: 10px 16px; font-size: 13px; }
  .tab-panel { grid-template-columns: 1fr; gap: 32px; }
  .panel-hero { font-size: 22px; }
  .visual-frame { width: 200px; height: 200px; }
  .visual-gif { width: 130px; height: 130px; }
}
</style>
