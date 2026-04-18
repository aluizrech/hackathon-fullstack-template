<script setup>
import { ref } from 'vue'
import { roomsStore } from '../store/rooms'
import { chatStore } from '../store/chat'
import { subscribeToRoom } from '../services/websocket'

const emit = defineEmits(['close'])

const name = ref('')
const description = ref('')
const visibility = ref('PUBLIC')
const error = ref(null)
const loading = ref(false)

async function create() {
  error.value = null
  if (!name.value.trim()) { error.value = 'Room name is required'; return }
  loading.value = true
  try {
    const room = await roomsStore.createRoom(name.value.trim(), description.value.trim(), visibility.value)
    subscribeToRoom(room.id)
    chatStore.selectRoom(room.id)
    emit('close')
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="modal-overlay" @click.self="$emit('close')">
    <div class="modal">
      <div class="modal-header">
        <h2>Create Room</h2>
        <button class="close-btn" @click="$emit('close')">✕</button>
      </div>
      <div class="modal-body">
        <label>Room name</label>
        <input v-model="name" class="field" placeholder="e.g. general" @keyup.enter="create" autofocus />
        <label>Description</label>
        <input v-model="description" class="field" placeholder="Optional description" />
        <label>Visibility</label>
        <div class="radio-group">
          <label><input type="radio" v-model="visibility" value="PUBLIC" /> Public</label>
          <label><input type="radio" v-model="visibility" value="PRIVATE" /> Private</label>
        </div>
        <p v-if="error" class="error">{{ error }}</p>
        <div class="actions">
          <button class="cancel-btn" @click="$emit('close')">Cancel</button>
          <button class="create-btn" @click="create" :disabled="loading">
            {{ loading ? 'Creating…' : 'Create' }}
          </button>
        </div>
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
.modal-header h2 { margin: 0; font-size: 1.1rem; color: #cdd6f4; }
.close-btn { background: none; border: none; color: #6c7086; font-size: 1.1rem; cursor: pointer; }
.close-btn:hover { color: #cdd6f4; }

.modal-body {
  padding: 20px;
  display: flex; flex-direction: column; gap: 8px;
}
label { font-size: 0.85rem; color: #a6adc8; }
.field {
  padding: 8px 12px; background: #313244; border: 1px solid #45475a;
  border-radius: 7px; color: #cdd6f4; font-size: 0.9rem; outline: none;
  box-sizing: border-box; width: 100%;
}
.field:focus { border-color: #89b4fa; }
.radio-group { display: flex; gap: 16px; }
.radio-group label { display: flex; align-items: center; gap: 6px; color: #cdd6f4; font-size: 0.9rem; cursor: pointer; }
.error { color: #f38ba8; font-size: 0.85rem; margin: 0; }
.actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 8px; }
.cancel-btn {
  background: #313244; border: 1px solid #45475a; color: #cdd6f4;
  padding: 7px 16px; border-radius: 7px; cursor: pointer; font-size: 0.9rem;
}
.cancel-btn:hover { background: #45475a; }
.create-btn {
  background: #89b4fa; border: none; color: #1e1e2e;
  padding: 7px 20px; border-radius: 7px; cursor: pointer; font-size: 0.9rem; font-weight: 700;
}
.create-btn:hover { background: #74c7ec; }
.create-btn:disabled { opacity: 0.5; cursor: default; }
</style>
