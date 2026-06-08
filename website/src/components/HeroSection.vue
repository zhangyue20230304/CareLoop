<script setup>
import { onMounted, ref } from 'vue'
import { useI18n } from '../composables/useI18n'
import PhoneMockup from './PhoneMockup.vue'

const { t } = useI18n()
const visible = ref(false)

const chatMessages = [
  { from: 'pet', text: '主人…你今天笑了3次，比昨天多1次哦' },
  { from: 'user', text: '你怎么知道的？' },
  { from: 'pet', text: '因为我一直在看你呀~' }
]

onMounted(() => {
  requestAnimationFrame(() => { visible.value = true })
})
</script>

<template>
  <section class="hero">
    <div class="hero-bg">
      <div class="glow glow-1"></div>
      <div class="glow glow-2"></div>
    </div>
    <div class="container hero-inner" :class="{ visible }">
      <div class="hero-content">
        <h1 class="hero-title">{{ t.hero.title1 }}<br><span class="accent">{{ t.hero.title2 }}</span></h1>
        <p class="hero-subtitle">{{ t.hero.subtitle1 }}<br>{{ t.hero.subtitle2 }}</p>
        <div class="hero-actions">
          <a href="#download" class="btn-primary">{{ t.hero.cta }}</a>
          <a href="#chat-demo" class="btn-secondary">{{ t.hero.secondary }}</a>
        </div>
        <div class="hero-stats">
          <span>144 种表情</span>
          <span class="dot">·</span>
          <span>7 个角色</span>
          <span class="dot">·</span>
          <span>AI 记忆</span>
        </div>
      </div>
      <div class="hero-phone">
        <PhoneMockup>
          <div class="chat-preview">
            <div class="chat-header">桌面宠物</div>
            <div class="chat-messages">
              <div v-for="(msg, i) in chatMessages" :key="i" class="msg" :class="msg.from">
                <div class="msg-bubble">{{ msg.text }}</div>
              </div>
            </div>
          </div>
        </PhoneMockup>
      </div>
    </div>
  </section>
</template>

<style scoped>
.hero {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  padding: 100px 0 80px;
  overflow: hidden;
}

.hero-bg {
  position: absolute;
  inset: 0;
  overflow: hidden;
}

.glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(100px);
  opacity: 0.4;
  animation: float 10s ease-in-out infinite;
}

.glow-1 {
  width: 600px;
  height: 600px;
  background: rgba(99, 102, 241, 0.15);
  top: -200px;
  right: -100px;
}

.glow-2 {
  width: 400px;
  height: 400px;
  background: rgba(236, 72, 153, 0.1);
  bottom: -100px;
  left: -50px;
  animation-delay: -5s;
}

@keyframes float {
  0%, 100% { transform: translate(0, 0); }
  50% { transform: translate(30px, -20px); }
}

.hero-inner {
  position: relative;
  display: grid;
  grid-template-columns: 1fr auto;
  align-items: center;
  gap: 80px;
  opacity: 0;
  transform: translateY(30px);
  transition: opacity 1s var(--ease-out), transform 1s var(--ease-out);
}

.hero-inner.visible {
  opacity: 1;
  transform: translateY(0);
}

.hero-title {
  font-size: 64px;
  font-weight: 700;
  line-height: 1.1;
  letter-spacing: -0.03em;
}

.accent {
  background: linear-gradient(135deg, #6366f1, #a855f7, #ec4899);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.hero-subtitle {
  margin-top: 24px;
  font-size: 20px;
  line-height: 1.6;
  color: var(--color-text-secondary);
}

.hero-actions {
  margin-top: 40px;
  display: flex;
  gap: 16px;
}

.hero-stats {
  margin-top: 32px;
  font-size: 14px;
  color: var(--color-text-secondary);
  display: flex;
  gap: 8px;
}

.dot { opacity: 0.4; }

.hero-phone {
  flex-shrink: 0;
}

.chat-preview {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.chat-header {
  padding: 40px 16px 12px;
  font-size: 14px;
  font-weight: 600;
  text-align: center;
  color: var(--color-text);
  border-bottom: 1px solid var(--color-border);
}

.chat-messages {
  flex: 1;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  justify-content: center;
}

.msg {
  display: flex;
}

.msg.pet { justify-content: flex-start; }
.msg.user { justify-content: flex-end; }

.msg-bubble {
  max-width: 80%;
  padding: 10px 14px;
  border-radius: 16px;
  font-size: 12px;
  line-height: 1.5;
}

.msg.pet .msg-bubble {
  background: rgba(99, 102, 241, 0.15);
  color: var(--color-text);
  border-bottom-left-radius: 4px;
}

.msg.user .msg-bubble {
  background: var(--color-accent);
  color: white;
  border-bottom-right-radius: 4px;
}

@media (max-width: 768px) {
  .hero-inner {
    grid-template-columns: 1fr;
    text-align: center;
    gap: 48px;
  }

  .hero-title { font-size: 36px; }
  .hero-subtitle { font-size: 17px; }
  .hero-actions { justify-content: center; flex-wrap: wrap; }
  .hero-stats { justify-content: center; }
}
</style>
