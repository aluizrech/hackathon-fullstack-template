<script setup>
import { onMounted, onUnmounted } from 'vue'
import { connect, disconnect } from '../services/websocket'
import { useActivityTracker } from '../composables/useActivityTracker'
import ChatLayout from '../components/ChatLayout.vue'

useActivityTracker()

onMounted(() => {
  connect()
})

onUnmounted(() => {
  disconnect()
})
</script>

<template>
  <ChatLayout />
</template>
