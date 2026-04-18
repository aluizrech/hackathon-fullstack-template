<script setup>
import { ref, watch } from 'vue'
import { roomsApi } from '../services/roomsApi'
import { roomsStore } from '../store/rooms'
import { chatStore } from '../store/chat'
import { subscribeToRoom } from '../services/websocket'

const emit = defineEmits(['close'])
const search = ref('')
const rooms = ref([])
const loading = ref(false)
const error = ref(null)
const joinError = ref(null)

async function fetchRooms() {
  loading.value = true
  error.value = null
  try {
    rooms.value = await roomsApi.getPublicRooms(search.value)
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

watch(search, fetchRooms, { immediate: true })

function isJoined(roomId) {
  return roomsStore.myRooms.some(r => r.id === roomId)
}

async function joinRoom(room) {
  joinError.value = null
  if (isJoined(room.id)) {
    chatStore.selectRoom(room.id)
    emit('close')
    return
  }
  try {
    await roomsStore.joinRoom(room.id)
    subscribeToRoom(room.id)
    chatStore.selectRoom(room.id)
    emit('close')
  } catch (e) {
    joinError.value = e.message
  }
}
</script>

<template>
  <div class="modal-overlay" @click.self="$emit('close')">
    <div class="modal">
      <div class="modal-header">
        <h2>Public Rooms</h2>
        <button class="close-btn" @click="$emit('close')">✕</button>
      </div>
      <div class="modal-body">
        <input v-model="search" class="search" placeholder="Search rooms…" autofocus />
        <div v-if="joinError" class="join-error">
          <span class="join-error-icon">⛔</span> {{ joinError }}
          <button class="join-error-close" @click="joinError = null">✕</button>
        </div>
        <div v-if="loading" class="hint">Loading…</div>
        <div v-else-if="error" class="hint error">{{ error }}</div>
        <table v-else class="room-table">
          <thead>
            <tr><th>Room</th><th>Description</th><th>Members</th><th></th></tr>
          </thead>
          <tbody>
            <tr v-for="room in rooms" :key="room.id">
              <td class="room-name"># {{ room.name }}</td>
              <td class="room-desc">{{ room.description }}</td>
              <td class="room-count">{{ room.memberCount }}</td>
              <td>
                <button class="join-btn" @click="joinRoom(room)">
                  {{ isJoined(room.id) ? 'Open' : 'Join' }}
                </button>
              </td>
            </tr>
            <tr v-if="rooms.length === 0">
              <td colspan="4" class="empty">No rooms found.</td>
            </tr>
          </tbody>
        </table>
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
  width: min(600px, 95vw); max-height: 80vh; display: flex; flex-direction: column; overflow: hidden;
}
.modal-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 20px; border-bottom: 1px solid #313244;
}
.modal-header h2 { margin: 0; font-size: 1.1rem; color: #cdd6f4; }
.close-btn { background: none; border: none; color: #6c7086; font-size: 1.1rem; cursor: pointer; }
.close-btn:hover { color: #cdd6f4; }

.modal-body { padding: 16px 20px; overflow-y: auto; flex: 1; display: flex; flex-direction: column; gap: 12px; }

.search {
  width: 100%; padding: 8px 12px; background: #313244; border: 1px solid #45475a;
  border-radius: 7px; color: #cdd6f4; font-size: 0.9rem; outline: none;
  box-sizing: border-box;
}
.search:focus { border-color: #89b4fa; }

.room-table { width: 100%; border-collapse: collapse; font-size: 0.88rem; }
.room-table th { color: #6c7086; font-weight: 600; text-align: left; padding: 6px 8px; border-bottom: 1px solid #313244; }
.room-table td { padding: 9px 8px; color: #cdd6f4; border-bottom: 1px solid #1e1e2e; }
.room-name { font-weight: 600; color: #89b4fa; white-space: nowrap; }
.room-desc { color: #a6adc8; max-width: 250px; }
.room-count { text-align: center; color: #6c7086; }
.empty { text-align: center; color: #6c7086; padding: 20px; }
.hint { color: #6c7086; font-size: 0.88rem; }
.hint.error { color: #f38ba8; }
.join-btn {
  background: #89b4fa; color: #1e1e2e; border: none;
  padding: 4px 14px; border-radius: 6px; font-weight: 700; font-size: 0.82rem; cursor: pointer;
}
.join-btn:hover { background: #74c7ec; }

.join-error {
  display: flex; align-items: center; gap: 8px;
  padding: 10px 14px; background: rgba(243,139,168,0.12);
  border: 1px solid rgba(243,139,168,0.4); border-radius: 8px;
  color: #f38ba8; font-size: 0.88rem;
}
.join-error-icon { flex-shrink: 0; }
.join-error-close {
  background: none; border: none; color: #f38ba8; cursor: pointer;
  margin-left: auto; font-size: 0.85rem; opacity: 0.7; padding: 0 2px;
}
.join-error-close:hover { opacity: 1; }
</style>
