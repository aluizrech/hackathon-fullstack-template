<script setup>
import { ref, computed } from 'vue'
import { chatStore } from '../store/chat'
import { roomsStore } from '../store/rooms'

defineProps({ compact: { type: Boolean, default: false } })

const publicCollapsed = ref(false)
const privateCollapsed = ref(false)

const publicRooms = computed(() => roomsStore.myPublicRooms)
const privateRooms = computed(() => roomsStore.myPrivateRooms)

function select(roomId) {
  chatStore.selectRoom(roomId)
}

function timeAgo(date) {
  if (!date) return ''
  const diff = Date.now() - new Date(date).getTime()
  const m = Math.floor(diff / 60000)
  if (m < 1) return 'now'
  if (m < 60) return `${m}m`
  const h = Math.floor(m / 60)
  if (h < 24) return `${h}h`
  return `${Math.floor(h / 24)}d`
}
</script>

<template>
  <div class="room-list">
    <div class="list-header">
      <span class="list-title">ROOMS</span>
    </div>

    <!-- Public Rooms -->
    <div class="group-header" @click="publicCollapsed = !publicCollapsed">
      <span class="chevron">{{ publicCollapsed ? '▶' : '▼' }}</span>
      <span>Public Rooms</span>
      <span v-if="publicRooms.reduce((s, r) => s + r.unreadCount, 0)" class="badge">
        {{ publicRooms.reduce((s, r) => s + r.unreadCount, 0) }}
      </span>
    </div>
    <template v-if="!publicCollapsed">
      <div
        v-for="room in publicRooms"
        :key="room.id"
        :class="['room-item', { active: chatStore.currentChat?.id === room.id }]"
        @click="select(room.id)"
      >
        <div class="room-row">
          <span class="room-name"># {{ room.name }}</span>
          <span v-if="room.unreadCount" class="badge">{{ room.unreadCount }}</span>
          <span v-else-if="room.lastMessage" class="room-time">{{ timeAgo(room.lastMessage.timestamp) }}</span>
        </div>
        <div v-if="!compact && room.lastMessage" class="room-preview">
          <span class="preview-author">{{ room.lastMessage.authorUsername }}:</span>
          {{ room.lastMessage.text.slice(0, 40) }}
        </div>
      </div>
    </template>

    <!-- Private Rooms -->
    <div class="group-header" @click="privateCollapsed = !privateCollapsed">
      <span class="chevron">{{ privateCollapsed ? '▶' : '▼' }}</span>
      <span>Private Rooms</span>
      <span v-if="privateRooms.reduce((s, r) => s + r.unreadCount, 0)" class="badge">
        {{ privateRooms.reduce((s, r) => s + r.unreadCount, 0) }}
      </span>
    </div>
    <template v-if="!privateCollapsed">
      <div
        v-for="room in privateRooms"
        :key="room.id"
        :class="['room-item', { active: chatStore.currentChat?.id === room.id }]"
        @click="select(room.id)"
      >
        <div class="room-row">
          <span class="room-name">🔒 {{ room.name }}</span>
          <span v-if="room.unreadCount" class="badge">{{ room.unreadCount }}</span>
          <span v-else-if="room.lastMessage" class="room-time">{{ timeAgo(room.lastMessage.timestamp) }}</span>
        </div>
        <div v-if="!compact && room.lastMessage" class="room-preview">
          <span class="preview-author">{{ room.lastMessage.authorUsername }}:</span>
          {{ room.lastMessage.text.slice(0, 40) }}
        </div>
      </div>
    </template>

  </div>
</template>

<style scoped>
.room-list { display: flex; flex-direction: column; }

.list-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 14px 4px;
}
.list-title { font-size: 0.72rem; font-weight: 700; text-transform: uppercase; letter-spacing: 0.06em; color: #6c7086; }

.group-header {
  display: flex; align-items: center; gap: 6px;
  padding: 5px 14px; cursor: pointer;
  font-size: 0.8rem; color: #a6adc8; font-weight: 600;
  user-select: none;
}
.group-header:hover { background: rgba(255,255,255,0.03); }
.chevron { font-size: 0.65rem; color: #6c7086; width: 10px; }

.room-item {
  padding: 5px 14px; cursor: pointer; border-radius: 4px; margin: 1px 4px;
}
.room-item:hover { background: rgba(255,255,255,0.05); }
.room-item.active { background: rgba(137,180,250,0.15); }

.room-row { display: flex; align-items: center; gap: 4px; }
.room-name { flex: 1; font-size: 0.88rem; color: #cdd6f4; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.room-item.active .room-name { color: #89b4fa; }

.badge {
  background: #f38ba8; color: #1e1e2e;
  font-size: 0.7rem; font-weight: 700;
  padding: 1px 5px; border-radius: 9px; flex-shrink: 0;
  min-width: 16px; text-align: center;
}
.room-time { font-size: 0.72rem; color: #6c7086; flex-shrink: 0; }

.room-preview {
  font-size: 0.78rem; color: #6c7086;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  margin-top: 1px;
}
.preview-author { color: #a6adc8; font-weight: 500; }
</style>
