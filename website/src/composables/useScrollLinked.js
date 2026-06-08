import { ref, onMounted, onUnmounted } from 'vue'

export function useScrollLinked(sectionRef) {
  const progress = ref(0)
  const isInView = ref(false)

  function update() {
    if (!sectionRef.value) return
    const rect = sectionRef.value.getBoundingClientRect()
    const vh = window.innerHeight
    const top = rect.top
    const height = rect.height

    if (top < vh && top + height > 0) {
      isInView.value = true
      progress.value = Math.max(0, Math.min(1, (vh - top) / (vh + height)))
    } else {
      isInView.value = false
    }
  }

  onMounted(() => {
    window.addEventListener('scroll', update, { passive: true })
    update()
  })

  onUnmounted(() => {
    window.removeEventListener('scroll', update)
  })

  return { progress, isInView }
}
