<script setup>
import NavBar from './components/NavBar.vue'
import HeroSection from './components/HeroSection.vue'
import EmotionShowcase from './components/EmotionShowcase.vue'
import FeaturesTab from './components/FeaturesTab.vue'
import CharacterGallery from './components/CharacterGallery.vue'
import ChatDemo from './components/ChatDemo.vue'
import PersonalityQuiz from './components/PersonalityQuiz.vue'
import DownloadSection from './components/DownloadSection.vue'
import Live2DWidget from './components/Live2DWidget.vue'
</script>

<template>
  <NavBar />
  <main>
    <HeroSection />
    <EmotionShowcase />
    <FeaturesTab />
    <CharacterGallery />
    <ChatDemo />
    <PersonalityQuiz />
    <DownloadSection />
  </main>
  <Live2DWidget />
</template>

<style scoped>
main {
  padding-top: 60px;
}
</style>
