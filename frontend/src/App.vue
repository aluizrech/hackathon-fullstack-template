<script setup>
import { ref, onMounted } from 'vue'
import { connect, sendMessage } from './services/websocket'

const messages = ref([])
const input = ref('')

onMounted(() => {
  connect((msg) => {
    messages.value.push(msg)
  })
})

function send() {
  sendMessage(input.value)
  input.value = ''
}
</script>

<template>
  <div>
    <h1>Vue WebSocket Test</h1>
    <input v-model="input" />
    <button @click="send">Send</button>

    <ul>
      <li v-for="m in messages" :key="m">{{ m }}</li>
    </ul>
  </div>
</template>
