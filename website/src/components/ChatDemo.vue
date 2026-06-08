<script setup>
import { ref } from 'vue'
import { useScrollReveal } from '../composables/useScrollReveal'
useScrollReveal()

const currentGif = ref('/animations/gremlin/idle.gif')
const reply = ref('')
const showReply = ref(false)

const prompts = [
  { label: '你好', response: '嘿嘿~你好呀！今天心情怎么样？', gif: '/animations/gremlin/happy.gif' },
  { label: '我累了', response: '辛苦了…要不要休息一下？我陪你~', gif: '/animations/pink/idle.gif' },
  { label: '你叫什么', response: '我叫小恶魔！虽然名字凶，但我很乖的哦~', gif: '/animations/gremlin/idle.gif' },
  { label: '我喜欢你', response: '！！！主人…我也…最喜欢你了…', gif: '/animations/pink/love.gif' }
]

function sendPrompt(p) {
  showReply.value = false
  currentGif.value = p.gif
  setTimeout(() => {
    reply.value = p.response
    showReply.value = true
  }, 500)
}
</script>

<template>
  <section id="chat-demo" class="chat-demo">
    <div class="container">
      <h2 class="section-title reveal">和它说句话试试</h2>
      <p class="section-subtitle reveal">点击下方关键词，看看它怎么回应</p>
      <div class="demo-stage reveal">
        <div class="demo-pet">
          <div class="pet-glow"></div>
          <img :src="currentGif" alt="pet" class="pet-gif" :key="currentGif">
        </div>
        <div class="reply-bubble" :class="{ visible: showReply }">
          {{ reply }}
        </div>
        <div class="prompt-bar">
          <button
            v-for="p in prompts"
            :key="p.label"
            class="prompt-btn"
            @click="sendPrompt(p)"
          >{{ p.label }}</button>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.chat-demo {
  padding: var(--spacing-section) 0;
}

.demo-stage {
  margin-top: var(--spacing-inner);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 24px;
}

.demo-pet {
  position: relative;
  width: 200px;
  height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.pet-glow {
  position: absolute;
  inset: -20px;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.1) 0%, transparent 70%);
  border-radius: 50%;
  animation: pulse 3s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { transform: scale(1); opacity: 0.5; }
  50% { transform: scale(1.1); opacity: 1; }
}

.pet-gif {
  width: 150px;
  height: 150px;
  object-fit: contain;
  position: relative;
  z-index: 1;
  transition: opacity 0.3s;
}

.reply-bubble {
  padding: 16px 24px;
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: 20px;
  font-size: 16px;
  color: var(--color-text);
  min-height: 56px;
  max-width: 400px;
  text-align: center;
  opacity: 0;
  transform: translateY(10px);
  transition: all 0.4s var(--ease-out);
}

.reply-bubble.visible {
  opacity: 1;
  transform: translateY(0);
}

.prompt-bar {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  justify-content: center;
}

.prompt-btn {
  padding: 12px 24px;
  font-size: 15px;
  font-weight: 500;
  color: var(--color-text-secondary);
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: 24px;
  transition: all 0.25s var(--ease-out);
}

.prompt-btn:hover {
  color: var(--color-text);
  border-color: var(--color-accent);
  background: rgba(99, 102, 241, 0.08);
  transform: translateY(-2px);
}

@media (max-width: 768px) {
  .demo-pet { width: 150px; height: 150px; }
  .pet-gif { width: 120px; height: 120px; }
  .prompt-btn { padding: 10px 18px; font-size: 14px; }
}
</style>
