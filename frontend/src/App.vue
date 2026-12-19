<template>
  <DynamicBackground />
  <router-view />
  <Live2D />
</template>

<script setup>
import { onMounted } from 'vue'
import { useSiteStore } from './stores/site'
import Live2D from './components/Live2D.vue'
import DynamicBackground from './components/blog/DynamicBackground.vue'

const siteStore = useSiteStore()

onMounted(() => {
  siteStore.fetchSettings()
})
</script>
