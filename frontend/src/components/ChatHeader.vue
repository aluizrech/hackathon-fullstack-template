<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { authStore } from '../store/auth'
import { chatStore } from '../store/chat'
import { roomsStore } from '../store/rooms'
import { presenceStore } from '../store/presence'
import { api } from '../services/api'
import { sessionsApi } from '../services/sessionsApi'
import PublicRoomCatalog from './PublicRoomCatalog.vue'
import CreateRoomModal from './CreateRoomModal.vue'
import UserProfileModal from './UserProfileModal.vue'
import PresenceIndicator from './PresenceIndicator.vue'
import NotificationBell from './NotificationBell.vue'

const router = useRouter()
const showPublicCatalog = ref(false)
const showCreateRoom = ref(false)
const showProfile = ref(false)
const showSessions = ref(false)

const sessions = ref([])
const sessionsLoading = ref(false)
const sessionsError = ref('')

const myPresence = computed(() => {
  if (!authStore.user?.id) return 'ONLINE'
  return presenceStore.get(authStore.user.id) || 'ONLINE'
})

async function openSessions() {
  showSessions.value = true
  sessionsLoading.value = true
  sessionsError.value = ''
  try {
    sessions.value = await sessionsApi.getActiveSessions()
  } catch (e) {
    sessionsError.value = 'Failed to load sessions'
  } finally {
    sessionsLoading.value = false
  }
}

async function logoutSession(id) {
  try {
    await sessionsApi.logoutSession(id)
    sessions.value = sessions.value.filter(s => s.id !== id)
  } catch {
    sessionsError.value = 'Failed to logout session'
  }
}

async function logout() {
  await api.logout().catch(() => {})
  authStore.logout()
  router.push('/auth')
}

function formatTotalUnread(n) {
  return n > 99 ? '99+' : String(n)
}

function formatDate(dt) {
  if (!dt) return 'Never'
  return new Date(dt).toLocaleString()
}

function shortUserAgent(ua) {
  if (!ua) return 'Unknown browser'
  if (ua.includes('Chrome')) return 'Chrome'
  if (ua.includes('Firefox')) return 'Firefox'
  if (ua.includes('Safari')) return 'Safari'
  if (ua.includes('Edge')) return 'Edge'
  return ua.substring(0, 40)
}
</script>

<template>
  <header class="chat-header">
    <button class="logo" @click="chatStore.currentChat = null" title="Back to home">💬 ChatApp</button>

    <nav class="nav">
      <button class="nav-btn" @click="showPublicCatalog = true">🌐 Public Rooms</button>
      <button class="nav-btn" @click="showCreateRoom = true">+ Create Room</button>
      <button class="nav-btn" @click="openSessions">🖥 Sessions</button>
    </nav>

    <div class="profile-area">
      <NotificationBell />
      <PresenceIndicator :status="myPresence" />
      <button class="username-btn" @click="showProfile = true" title="View profile">
        {{ authStore.user?.username ?? 'You' }}
      </button>
      <button class="gear-btn" @click="showProfile = true" title="Settings">⚙️</button>
      <button class="sign-out-btn" @click="logout">Sign out</button>
    </div>

    <PublicRoomCatalog v-if="showPublicCatalog" @close="showPublicCatalog = false" />
    <CreateRoomModal v-if="showCreateRoom" @close="showCreateRoom = false" />
    <UserProfileModal v-if="showProfile" @close="showProfile = false" />

    <div v-if="showSessions" class="modal-overlay" @click.self="showSessions = false">
      <div class="modal">
        <div class="modal-header">
          <h2>Active Sessions</h2>
          <button class="close-btn" @click="showSessions = false">✕</button>
        </div>
        <div class="modal-body">
          <div v-if="sessionsLoading" class="sessions-msg">Loading…</div>
          <div v-else-if="sessionsError" class="sessions-msg error">{{ sessionsError }}</div>
          <div v-else-if="!sessions.length" class="sessions-msg">No active sessions found.</div>
          <div v-for="s in sessions" :key="s.id" class="session-item">
            <div class="session-info">
              <strong>{{ shortUserAgent(s.userAgent) }}{{ s.current ? ' (this device)' : '' }}</strong>
              <span>IP: {{ s.ipAddress || 'Unknown' }}</span>
              <span>Last active: {{ formatDate(s.lastActivityAt) }}</span>
              <span>Created: {{ formatDate(s.createdAt) }}</span>
            </div>
            <div class="session-actions">
              <span v-if="s.current" class="current-badge">Current</span>
              <button v-else class="logout-session-btn" @click="logoutSession(s.id)">Logout</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </header>
</template>

<style scoped>
.chat-header {
  display: flex; align-items: center; gap: 12px;
  padding: 0 16px;
  height: 50px;
  background: #1e1e2e;
  border-bottom: 1px solid #313244;
  flex-shrink: 0;
  z-index: 10;
}

.logo {
  font-size: 1.1rem; font-weight: 700; color: #89b4fa; flex-shrink: 0;
  background: none; border: none; cursor: pointer; padding: 4px 8px;
  border-radius: 6px; transition: background 0.15s;
}
.logo:hover { background: rgba(137,180,250,0.12); }

.nav { display: flex; align-items: center; gap: 2px; flex: 1; }

.nav-btn {
  background: none; border: none; color: #a6adc8;
  font-size: 0.85rem; padding: 5px 10px; cursor: pointer;
  border-radius: 6px; position: relative; display: flex; align-items: center; gap: 5px;
  transition: background 0.1s, color 0.1s;
}
.nav-btn:hover { background: #313244; color: #cdd6f4; }

.nav-badge {
  background: #f38ba8; color: #1e1e2e;
  font-size: 0.68rem; font-weight: 700;
  padding: 1px 4px; border-radius: 8px;
}

.profile-area {
  display: flex; align-items: center; gap: 8px; flex-shrink: 0;
  margin-left: auto;
}

.presence-dot {
  width: 9px; height: 9px; border-radius: 50%;
}
.presence-dot.online { background: #a6e3a1; }
.presence-dot.afk { background: #f9e2af; }
.presence-dot.offline { background: #585b70; }

.username { font-size: 0.88rem; color: #cdd6f4; font-weight: 600; }
.username-btn {
  font-size: 0.88rem; color: #cdd6f4; font-weight: 600;
  background: none; border: none; cursor: pointer; padding: 4px 8px;
  border-radius: 6px; transition: background 0.15s;
}
.username-btn:hover { background: rgba(205,214,244,0.1); }

.gear-btn {
  background: none; border: none; color: #a6adc8;
  font-size: 0.95rem; padding: 4px 6px; cursor: pointer;
  border-radius: 6px; transition: background 0.1s;
}
.gear-btn:hover { background: #313244; color: #cdd6f4; }

.sign-out-btn {
  background: none; border: 1px solid #45475a;
  color: #a6adc8; font-size: 0.82rem; padding: 4px 10px;
  border-radius: 6px; cursor: pointer; transition: all 0.1s;
}
.sign-out-btn:hover { border-color: #f38ba8; color: #f38ba8; }

/* inline modals */
.modal-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.6);
  display: flex; align-items: center; justify-content: center; z-index: 1000;
}
.modal {
  background: #1e1e2e; border: 1px solid #45475a; border-radius: 12px;
  width: min(500px, 95vw); max-height: 70vh; display: flex; flex-direction: column; overflow: hidden;
}
.modal-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 20px; border-bottom: 1px solid #313244;
}
.modal-header h2 { margin: 0; font-size: 1.1rem; color: #cdd6f4; }
.close-btn { background: none; border: none; color: #6c7086; font-size: 1.1rem; cursor: pointer; }
.modal-body { padding: 16px 20px; overflow-y: auto; }
.sessions-msg { color: #6c7086; font-size: 0.9rem; padding: 8px 0; }
.sessions-msg.error { color: #f38ba8; }
.session-item {
  display: flex; align-items: flex-start; justify-content: space-between;
  padding: 10px; background: #313244; border-radius: 7px; margin-bottom: 8px;
}
.session-info { display: flex; flex-direction: column; gap: 3px; font-size: 0.88rem; color: #cdd6f4; }
.session-info span { font-size: 0.78rem; color: #6c7086; }
.session-actions { display: flex; align-items: center; flex-shrink: 0; margin-left: 12px; }
.current-badge {
  background: #a6e3a1; color: #1e1e2e; font-size: 0.72rem;
  font-weight: 700; padding: 2px 8px; border-radius: 6px;
}
.logout-session-btn {
  background: none; border: 1px solid #f38ba8; color: #f38ba8;
  font-size: 0.78rem; padding: 3px 10px; border-radius: 6px; cursor: pointer;
}
.logout-session-btn:hover { background: #f38ba8; color: #1e1e2e; }
</style>
