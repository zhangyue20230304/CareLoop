<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useI18n } from '../composables/useI18n'

const { t, locale, toggleLocale } = useI18n()
const scrolled = ref(false)

function onScroll() {
  scrolled.value = window.scrollY > 10
}

onMounted(() => window.addEventListener('scroll', onScroll))
onUnmounted(() => window.removeEventListener('scroll', onScroll))
</script>

<template>
  <nav class="navbar" :class="{ scrolled }">
    <div class="navbar-inner container">
      <a href="#" class="logo">桌面宠物</a>
      <div class="nav-links">
        <a href="#features">{{ t.nav.features }}</a>
        <a href="#characters">{{ t.nav.characters }}</a>
        <a href="#quiz">{{ t.nav.quiz }}</a>
        <button class="lang-btn" @click="toggleLocale">{{ locale === 'zh' ? 'EN' : '中' }}</button>
        <a href="#download" class="nav-cta">{{ t.nav.download }}</a>
      </div>
    </div>
  </nav>
</template>

<style scoped>
.navbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  height: var(--nav-height);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  background: rgba(10, 10, 15, 0.8);
  transition: box-shadow 0.3s;
}

.navbar.scrolled {
  box-shadow: 0 1px 0 var(--color-border);
}

.navbar-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 100%;
}

.logo {
  font-size: 18px;
  font-weight: 700;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 32px;
}

.nav-links a {
  font-size: 14px;
  color: var(--color-text-secondary);
  transition: color 0.2s;
}

.nav-links a:hover {
  color: var(--color-text);
}

.lang-btn {
  padding: 6px 12px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-secondary);
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  transition: all 0.2s;
}

.lang-btn:hover {
  color: var(--color-text);
  border-color: rgba(255, 255, 255, 0.15);
}

.nav-cta {
  padding: 8px 16px;
  background: var(--color-accent);
  color: #ffffff !important;
  border-radius: var(--radius-sm);
  font-weight: 500;
  box-shadow: 0 0 15px rgba(99, 102, 241, 0.2);
}

@media (max-width: 768px) {
  .nav-links { gap: 16px; }
  .nav-links a:not(.nav-cta) { display: none; }
}
</style>
