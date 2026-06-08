<script setup>
import { ref, computed } from 'vue'
import { useScrollReveal } from '../composables/useScrollReveal'
import { useI18n } from '../composables/useI18n'
useScrollReveal()

const { t, locale } = useI18n()
const stage = ref('intro')
const currentQ = ref(0)
const answers = ref([])

const scoreMap = [
  [{ boldness: 3, curiosity: 1 }, { boldness: 0, curiosity: 2 }, { boldness: 1, playfulness: 2 }],
  [{ sociability: 3, playfulness: 1 }, { sociability: 0, stubbornness: 1 }, { sociability: 2, curiosity: 1 }],
  [{ playfulness: 3, boldness: 1 }, { playfulness: 0, sociability: 1 }, { playfulness: 2, curiosity: 1 }],
  [{ curiosity: 3, boldness: 2 }, { curiosity: 2, stubbornness: 1 }, { curiosity: 0, stubbornness: 2 }]
]

const dims = ['boldness', 'sociability', 'playfulness', 'stubbornness', 'curiosity']
const dimLabels = { zh: ['大胆', '社交', '顽皮', '执拗', '好奇'], en: ['Bold', 'Social', 'Playful', 'Stubborn', 'Curious'] }

const result = computed(() => {
  const scores = { boldness: 1, sociability: 1, playfulness: 1, stubbornness: 1, curiosity: 1 }
  for (const a of answers.value) {
    for (const [k, v] of Object.entries(a)) {
      scores[k] = (scores[k] || 0) + v
    }
  }
  const maxDim = dims.reduce((a, b) => scores[a] > scores[b] ? a : b)
  return { scores, maxDim }
})

const radarPoints = computed(() => {
  const scores = result.value.scores
  const maxScore = Math.max(...Object.values(scores))
  const cx = 100, cy = 100, r = 70
  return dims.map((dim, i) => {
    const angle = (Math.PI * 2 * i) / dims.length - Math.PI / 2
    const ratio = scores[dim] / maxScore
    return `${cx + r * ratio * Math.cos(angle)},${cy + r * ratio * Math.sin(angle)}`
  }).join(' ')
})

const radarLabels = computed(() => {
  const cx = 100, cy = 100, r = 90
  const labels = dimLabels[locale.value]
  return dims.map((_, i) => {
    const angle = (Math.PI * 2 * i) / dims.length - Math.PI / 2
    return { x: cx + r * Math.cos(angle), y: cy + r * Math.sin(angle), label: labels[i] }
  })
})

function startQuiz() {
  stage.value = 'quiz'
  currentQ.value = 0
  answers.value = []
}

function selectOption(qIdx, optIdx) {
  answers.value.push(scoreMap[qIdx][optIdx])
  if (currentQ.value < 3) {
    currentQ.value++
  } else {
    stage.value = 'result'
  }
}
</script>

<template>
  <section id="quiz" class="quiz">
    <div class="container">
      <transition name="slide" mode="out-in">
        <div v-if="stage === 'intro'" key="intro" class="quiz-intro reveal">
          <h2 class="section-title">{{ t.quiz.title }}</h2>
          <p class="section-subtitle">{{ t.quiz.subtitle }}</p>
          <p class="quiz-hint">{{ t.quiz.hint }}</p>
          <button class="btn-primary quiz-start" @click="startQuiz">{{ t.quiz.start }}</button>
        </div>

        <div v-else-if="stage === 'quiz'" :key="'q' + currentQ" class="quiz-question">
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: ((currentQ + 1) / 4 * 100) + '%' }"></div>
          </div>
          <p class="q-number">{{ currentQ + 1 }} / 4</p>
          <h3 class="q-text">{{ t.quiz.questions[currentQ].text }}</h3>
          <div class="q-options">
            <button
              v-for="(opt, i) in t.quiz.questions[currentQ].options"
              :key="i"
              class="q-option"
              @click="selectOption(currentQ, i)"
            >
              {{ opt }}
            </button>
          </div>
        </div>

        <div v-else key="result" class="quiz-result">
          <div class="result-card">
            <div class="result-radar">
              <svg viewBox="0 0 200 200" class="radar-svg">
                <polygon
                  v-for="n in 3"
                  :key="n"
                  :points="dims.map((_, i) => {
                    const angle = (Math.PI * 2 * i) / dims.length - Math.PI / 2
                    const r2 = 70 * (n / 3)
                    return `${100 + r2 * Math.cos(angle)},${100 + r2 * Math.sin(angle)}`
                  }).join(' ')"
                  class="radar-grid"
                />
                <polygon :points="radarPoints" class="radar-area" />
                <text
                  v-for="label in radarLabels"
                  :key="label.label"
                  :x="label.x"
                  :y="label.y"
                  class="radar-label"
                  text-anchor="middle"
                  dominant-baseline="middle"
                >{{ label.label }}</text>
              </svg>
            </div>
            <div class="result-info">
              <h3 class="result-type">{{ t.quiz.results[result.maxDim].title }}</h3>
              <p class="result-desc">{{ t.quiz.results[result.maxDim].desc }}</p>
              <p class="result-pet">{{ t.quiz.matchPet }}<strong>{{ t.quiz.results[result.maxDim].pet }}</strong></p>
              <a href="#download" class="btn-primary result-cta">{{ t.quiz.cta }}</a>
            </div>
          </div>
          <button class="retry-btn" @click="startQuiz">{{ t.quiz.retry }}</button>
        </div>
      </transition>
    </div>
  </section>
</template>

<style scoped>
.quiz { padding: var(--spacing-section) 0; background: var(--color-bg-alt); }
.quiz-intro { text-align: center; }
.section-title { font-size: 40px; font-weight: 700; letter-spacing: -0.02em; }
.section-subtitle { margin-top: 12px; font-size: 18px; color: var(--color-text-secondary); }
.quiz-hint { margin-top: 8px; font-size: 15px; color: var(--color-text-secondary); opacity: 0.7; }
.quiz-start { margin-top: 32px; }
.quiz-question { max-width: 600px; margin: 0 auto; text-align: center; }
.progress-bar { width: 100%; height: 4px; background: var(--color-border); border-radius: 2px; overflow: hidden; margin-bottom: 32px; }
.progress-fill { height: 100%; background: var(--color-accent); transition: width 0.4s ease; }
.q-number { font-size: 14px; color: var(--color-text-secondary); margin-bottom: 12px; }
.q-text { font-size: 24px; font-weight: 600; line-height: 1.4; margin-bottom: 40px; }
.q-options { display: flex; flex-direction: column; gap: 12px; }
.q-option { padding: 18px 24px; background: var(--color-card); border: 1px solid var(--color-border); border-radius: var(--radius-md); font-size: 16px; color: var(--color-text); text-align: left; transition: all 0.2s; }
.q-option:hover { border-color: var(--color-accent); background: #f0f7ff; transform: translateX(4px); }
.quiz-result { text-align: center; }
.result-card { display: grid; grid-template-columns: 1fr 1fr; gap: 48px; align-items: center; max-width: 700px; margin: 0 auto; padding: 48px; background: var(--color-card); border-radius: var(--radius-xl); box-shadow: 0 20px 60px rgba(0, 0, 0, 0.08); }
.radar-svg { width: 100%; max-width: 200px; margin: 0 auto; display: block; }
.radar-grid { fill: none; stroke: var(--color-border); stroke-width: 1; }
.radar-area { fill: rgba(0, 122, 255, 0.15); stroke: var(--color-accent); stroke-width: 2; }
.radar-label { font-size: 11px; fill: var(--color-text-secondary); }
.result-info { text-align: left; }
.result-type { font-size: 24px; font-weight: 700; color: var(--color-accent); }
.result-desc { margin-top: 12px; font-size: 15px; color: var(--color-text-secondary); line-height: 1.6; }
.result-pet { margin-top: 16px; font-size: 15px; }
.result-cta { margin-top: 24px; }
.retry-btn { margin-top: 24px; font-size: 14px; color: var(--color-text-secondary); text-decoration: underline; background: none; }
.slide-enter-active, .slide-leave-active { transition: all 0.35s ease; }
.slide-enter-from { opacity: 0; transform: translateX(30px); }
.slide-leave-to { opacity: 0; transform: translateX(-30px); }
@media (max-width: 768px) { .section-title { font-size: 28px; } .q-text { font-size: 20px; } .result-card { grid-template-columns: 1fr; padding: 32px 24px; gap: 32px; } }
</style>
