import { ref, computed } from 'vue'
import zh from '../i18n/zh.js'
import en from '../i18n/en.js'

const messages = { zh, en }
const locale = ref(navigator.language.startsWith('zh') ? 'zh' : 'en')

export function useI18n() {
  const t = computed(() => messages[locale.value])

  function setLocale(lang) {
    locale.value = lang
  }

  function toggleLocale() {
    locale.value = locale.value === 'zh' ? 'en' : 'zh'
  }

  return { t, locale, setLocale, toggleLocale }
}
