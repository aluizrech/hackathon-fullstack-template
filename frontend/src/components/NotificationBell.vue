<script setup>
import { ref } from 'vue'
import { notificationStore } from '../store/notificationStore'
import { friendsStore } from '../store/friends'
import { roomsStore } from '../store/rooms'

const open = ref(false)

function toggle() {
  open.value = !open.value
  if (open.value) notificationStore.markRead()
}

function close() { open.value = false }

async function acceptFriend(id) {
  try { await friendsStore.acceptRequest(id) } catch {}
}

async function rejectFriend(id) {
  try { await friendsStore.rejectRequest(id) } catch {}
}

async function acceptRoom(roomId) {
  try { await roomsStore.acceptInvitation(roomId) } catch {}
}

async function declineRoom(roomId) {
  try { await roomsStore.declineInvitation(roomId) } catch {}
}

function formatDate(dt) {
  if (!dt) return ''
  return new Date(dt).toLocaleDateString(undefined, { month: 'short', day: 'numeric' })
}
</script>

<template>
  <div class="notif-wrapper">
    <button class="notif-btn" @click="toggle" title="Notifications">
      🔔
      <span v-if="notificationStore.unreadCount" class="notif-badge">
        {{ notificationStore.unreadCount > 99 ? '99+' : notificationStore.unreadCount }}
      </span>
    </button>

    <div v-if="open" class="notif-dropdown">
      <div class="dropdown-header">
        <span>Notifications</span>
        <button class="close-btn" @click="close">✕</button>
      </div>

      <div v-if="!notificationStore.all.length" class="empty-msg">No notifications</div>

      <div v-for="n in notificationStore.all" :key="n.id" class="notif-item" :class="{ unread: n.ts > notificationStore.readAt }">
        <!-- Friend request -->
        <template v-if="n.kind === 'friend'">
          <div class="notif-icon">👤</div>
          <div class="notif-content">
            <div class="notif-title">
              <strong>{{ n.data.senderUsername }}</strong> sent you a friend request
              <span v-if="n.data.message" class="notif-msg">"{{ n.data.message }}"</span>
            </div>
            <div class="notif-date">{{ formatDate(n.data.createdAt) }}</div>
            <div class="notif-actions">
              <button class="action accept" @click="acceptFriend(n.data.id)">Accept</button>
              <button class="action decline" @click="rejectFriend(n.data.id)">Decline</button>
            </div>
          </div>
        </template>

        <!-- Room invitation -->
        <template v-else-if="n.kind === 'room'">
          <div class="notif-icon">🏠</div>
          <div class="notif-content">
            <div class="notif-title">
              <strong>{{ n.data.invitedByUsername }}</strong> invited you to
              <strong>{{ n.data.roomName }}</strong>
            </div>
            <div class="notif-date">{{ formatDate(n.data.createdAt) }}</div>
            <div class="notif-actions">
              <button class="action accept" @click="acceptRoom(n.data.roomId)">Accept</button>
              <button class="action decline" @click="declineRoom(n.data.roomId)">Decline</button>
            </div>
          </div>
        </template>
      </div>
    </div>

    <div v-if="open" class="backdrop" @click="close" />
  </div>
</template>

<style scoped>
.notif-wrapper { position: relative; }

.notif-btn {
  background: none; border: none; color: #a6adc8;
  font-size: 1rem; padding: 5px 7px; cursor: pointer;
  border-radius: 6px; position: relative;
  transition: background 0.1s, color 0.1s;
}
.notif-btn:hover { background: #313244; color: #cdd6f4; }

.notif-badge {
  position: absolute; top: -2px; right: -2px;
  background: #f38ba8; color: #1e1e2e; font-size: 0.6rem; font-weight: 700;
  min-width: 15px; height: 15px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center; padding: 0 2px;
}

.notif-dropdown {
  position: absolute; top: calc(100% + 6px); right: 0;
  width: 320px; max-height: 420px; overflow-y: auto;
  background: #1e1e2e; border: 1px solid #45475a; border-radius: 10px;
  box-shadow: 0 8px 24px rgba(0,0,0,0.5);
  z-index: 2000;
  display: flex; flex-direction: column;
}

.backdrop {
  position: fixed; inset: 0; z-index: 1999;
}

.dropdown-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 12px 16px; border-bottom: 1px solid #313244;
  font-size: 0.85rem; font-weight: 700; color: #cdd6f4;
  flex-shrink: 0;
}
.close-btn { background: none; border: none; color: #6c7086; font-size: 1rem; cursor: pointer; }
.close-btn:hover { color: #cdd6f4; }

.empty-msg { padding: 20px 16px; font-size: 0.85rem; color: #6c7086; text-align: center; }

.notif-item {
  display: flex; gap: 10px; padding: 12px 16px;
  border-bottom: 1px solid #313244;
  transition: background 0.1s;
}
.notif-item:last-child { border-bottom: none; }
.notif-item.unread { background: rgba(137,180,250,0.05); }

.notif-icon { font-size: 1.2rem; flex-shrink: 0; padding-top: 1px; }

.notif-content { flex: 1; display: flex; flex-direction: column; gap: 4px; }
.notif-title { font-size: 0.83rem; color: #cdd6f4; line-height: 1.4; }
.notif-msg { font-style: italic; color: #a6adc8; }
.notif-date { font-size: 0.75rem; color: #6c7086; }

.notif-actions { display: flex; gap: 6px; margin-top: 2px; }
.action {
  border: none; border-radius: 5px; font-size: 0.78rem; font-weight: 600;
  padding: 3px 10px; cursor: pointer; transition: background 0.1s;
}
.action.accept { background: #a6e3a1; color: #1e1e2e; }
.action.accept:hover { background: #94d89a; }
.action.decline { background: rgba(243,139,168,0.15); color: #f38ba8; border: 1px solid rgba(243,139,168,0.3); }
.action.decline:hover { background: rgba(243,139,168,0.25); }
</style>
