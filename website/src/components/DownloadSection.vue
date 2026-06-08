<script setup>
import { useScrollReveal } from '../composables/useScrollReveal'
import { useI18n } from '../composables/useI18n'
useScrollReveal()
const { t } = useI18n()
</script>

<template>
  <section id="download" class="download">
    <div class="container">
      <div class="download-content reveal">
        <h2 class="download-title">{{ t.download.title }}</h2>
        <p class="download-subtitle">{{ t.download.subtitle }}</p>
        <div class="stats">
          <div v-for="stat in t.download.stats" :key="stat.label" class="stat">
            <span class="stat-num">{{ stat.num }}</span>
            <span class="stat-label">{{ stat.label }}</span>
          </div>
        </div>
        <div class="download-actions">
          <a href="#" class="btn-primary download-btn">{{ t.download.apk }}</a>
          <a href="#" class="btn-secondary download-btn disabled">
            {{ t.download.store }}
            <span class="coming-soon">{{ t.download.comingSoon }}</span>
          </a>
        </div>
        <p class="download-note">{{ t.download.note }}</p>
      </div>
    </div>
    <footer class="footer">
      <div class="container">
        <p>{{ t.download.footer }}</p>
      </div>
    </footer>
  </section>
</template>

<style scoped>
.download { padding: var(--spacing-section) 0 0; }
.download-content { text-align: center; padding: 80px 0; }
.download-title { font-size: 48px; font-weight: 700; letter-spacing: -0.02em; }
.download-subtitle { margin-top: 16px; font-size: 20px; color: var(--color-text-secondary); max-width: 500px; margin-left: auto; margin-right: auto; }
.stats { display: flex; justify-content: center; gap: 48px; margin-top: 40px; }
.stat { display: flex; flex-direction: column; align-items: center; }
.stat-num { font-size: 36px; font-weight: 700; color: var(--color-accent); }
.stat-label { font-size: 14px; color: var(--color-text-secondary); margin-top: 4px; }
.download-actions { margin-top: 40px; display: flex; justify-content: center; gap: 16px; flex-wrap: wrap; }
.download-btn { min-width: 180px; }
.disabled { position: relative; pointer-events: none; opacity: 0.6; }
.coming-soon { display: block; font-size: 12px; font-weight: 400; margin-top: 2px; opacity: 0.7; }
.download-note { margin-top: 24px; font-size: 14px; color: var(--color-text-secondary); }
.footer { margin-top: 80px; padding: 24px 0; border-top: 1px solid var(--color-border); text-align: center; }
.footer p { font-size: 13px; color: var(--color-text-secondary); }
@media (max-width: 768px) { .download-title { font-size: 32px; } .download-subtitle { font-size: 17px; } .stats { gap: 24px; } .stat-num { font-size: 28px; } }
</style>
