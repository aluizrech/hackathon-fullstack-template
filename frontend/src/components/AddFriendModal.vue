<script setup>
import { ref } from 'vue'
import { friendsStore } from '../store/friends'

const emit = defineEmits(['close'])

const username = ref('')
const message = ref('')
const loading = ref(false)
const error = ref('')
const success = ref('')

async function send() {
  if (!username.value.trim() || loading.value) return
  loading.value = true
  error.value = ''
  success.value = ''
  try {
    await friendsStore.sendRequest(username.value.trim(), message.value.trim() || null)
    success.value = `Friend request sent to ${username.value}`
    username.value = ''
    message.value = ''
  } catch (e) {
    if (e.status === 409) error.value = 'Request already pending or you are already friends'
    else if (e.status === 403) error.value = 'You cannot send a request to this user'
    else if (e.status === 404) error.value = 'User not found'
    else error.value = e.message || 'Failed to send request'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="modal-overlay" @click.self="$emit('close')">
    <div class="modal">
      <div class="modal-header">
        <h2>Add Friend</h2>
        <button class="close-btn" @click="$emit('close')">✕</button>
      </div>
      <div class="modal-body">
        <label>Username</label>
        <input
          v-model="username"
          class="field"
          placeholder="Enter username…"
          autofocus
          @keydown.enter="send"
        />
        <label>Message (optional)</label>
        <input v-model="message" class="field" placeholder="Hello! Let's connect." />
        <p v-if="error" class="error">{{ error }}</p>
        <p v-if="success" class="success">{{ success }}</p>
        <button class="send-btn" :disabled="loading || !username.trim()" @click="send">
          {{ loading ? 'Sending…' : 'Send Request' }}
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.modal-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.6);
  display: flex; align-items: center; justify-content: center; z-index: 1000;
}
.modal {
  background: #1e1e2e; border: 1px solid #45475a; border-radius: 12px;
  width: min(420px, 95vw); overflow: hidden;
}
.modal-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 20px; border-bottom: 1px solid #313244;
}
.modal-header h2 { margin: 0; font-size: 1.05rem; color: #cdd6f4; }
.close-btn { background: none; border: none; color: #6c7086; font-size: 1.1rem; cursor: pointer; }
.close-btn:hover { color: #cdd6f4; }
.modal-body { padding: 20px; display: flex; flex-direction: column; gap: 8px; }
label { font-size: 0.83rem; color: #a6adc8; }
.field {
  padding: 8px 10px; background: #313244; border: 1px solid #45475a;
  border-radius: 7px; color: #cdd6f4; font-size: 0.9rem; outline: none;
}
.field:focus { border-color: #89b4fa; }
.error { color: #f38ba8; font-size: 0.83rem; margin: 0; }
.success { color: #a6e3a1; font-size: 0.83rem; margin: 0; }
.send-btn {
  margin-top: 6px; background: #89b4fa; color: #1e1e2e; border: none;
  border-radius: 8px; padding: 9px; font-weight: 700; font-size: 0.9rem;
  cursor: pointer; transition: background 0.15s;
}
.send-btn:hover:not(:disabled) { background: #74c7ec; }
.send-btn:disabled { opacity: 0.5; cursor: not-allowed; }
</style>
