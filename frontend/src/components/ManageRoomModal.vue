<script setup>
import { ref, computed, watch } from 'vue'
import { chatStore } from '../store/chat'
import { roomsStore } from '../store/rooms'

const props = defineProps({
  roomId: { type: Number, required: true },
  initialTab: { type: String, default: 'members' },
})
const emit = defineEmits(['close'])

const activeTab = ref(props.initialTab)
const tabs = ['members', 'admins', 'banned', 'invitations', 'settings']

const room = computed(() => chatStore.currentRoom)
const members = computed(() => chatStore.currentMembers)
const banned = computed(() => chatStore.currentBanned)

const memberSearch = ref('')
const filteredMembers = computed(() =>
  members.value.filter(m => m.username.toLowerCase().includes(memberSearch.value.toLowerCase()))
)

const inviteUsername = ref('')
const inviteError = ref(null)
const inviteSent = ref(false)

const roomName = ref(room.value?.name ?? '')
const roomDescription = ref(room.value?.description ?? '')
const roomVisibility = ref(room.value?.visibility ?? 'PUBLIC')

watch(() => room.value, r => {
  if (r) {
    roomName.value = r.name
    roomDescription.value = r.description
    roomVisibility.value = r.visibility
  }
}, { immediate: true })

watch(activeTab, tab => {
  if (tab === 'banned') roomsStore.loadBanned(props.roomId)
})

async function banMember(userId) {
  try { await roomsStore.removeMember(props.roomId, userId) } catch (e) { alert(e.message) }
}

async function unbanMember(userId) {
  try { await roomsStore.unbanUser(props.roomId, userId) } catch (e) { alert(e.message) }
}

async function toggleAdmin(member) {
  try {
    if (member.role === 'admin') await roomsStore.revokeAdmin(props.roomId, member.userId)
    else await roomsStore.grantAdmin(props.roomId, member.userId)
  } catch (e) { alert(e.message) }
}

async function sendInvite() {
  inviteError.value = null
  inviteSent.value = false
  try {
    await roomsStore.inviteUser(props.roomId, inviteUsername.value.trim())
    inviteSent.value = true
    inviteUsername.value = ''
  } catch (e) {
    inviteError.value = e.message
  }
}

async function saveSettings() {
  try {
    await roomsStore.updateRoom(props.roomId, {
      name: roomName.value,
      description: roomDescription.value,
      visibility: roomVisibility.value,
    })
  } catch (e) { alert(e.message) }
}

async function deleteRoom() {
  if (!confirm(`Delete room "${room.value?.name}"? This cannot be undone.`)) return
  try {
    await roomsStore.deleteRoom(props.roomId)
    if (chatStore.currentChat?.id === props.roomId) chatStore.currentChat = null
    emit('close')
  } catch (e) { alert(e.message) }
}

function formatDate(d) {
  return d ? new Date(d).toLocaleString() : '—'
}
</script>

<template>
  <div class="modal-overlay" @click.self="$emit('close')">
    <div class="modal">
      <div class="modal-header">
        <h2>Manage Room: #{{ room?.name }}</h2>
        <button class="close-btn" @click="$emit('close')">✕</button>
      </div>

      <div class="tabs">
        <button
          v-for="tab in tabs"
          :key="tab"
          :class="['tab', { active: activeTab === tab }]"
          @click="activeTab = tab"
        >{{ tab }}</button>
      </div>

      <div class="tab-content">

        <!-- MEMBERS -->
        <div v-if="activeTab === 'members'">
          <input v-model="memberSearch" class="search" placeholder="Search member…" />
          <table class="member-table">
            <thead>
              <tr><th>Username</th><th>Role</th><th>Actions</th></tr>
            </thead>
            <tbody>
              <tr v-for="m in filteredMembers" :key="m.userId">
                <td>{{ m.username }}</td>
                <td>{{ m.role }}</td>
                <td class="actions">
                  <template v-if="m.role === 'owner'">—</template>
                  <template v-else>
                    <button class="action-btn" @click="toggleAdmin(m)">
                      {{ m.role === 'admin' ? 'Remove admin' : 'Make admin' }}
                    </button>
                    <button class="action-btn danger" @click="banMember(m.userId)">Ban</button>
                  </template>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- ADMINS -->
        <div v-if="activeTab === 'admins'">
          <table class="member-table">
            <tbody>
              <tr v-for="m in members.filter(m => m.role === 'admin' || m.role === 'owner')" :key="m.userId">
                <td>{{ m.username }}</td>
                <td>{{ m.role === 'owner' ? 'owner' : 'admin' }}</td>
                <td>
                  <button v-if="m.role === 'admin'" class="action-btn danger" @click="toggleAdmin(m)">
                    Remove admin
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- BANNED -->
        <div v-if="activeTab === 'banned'">
          <table class="member-table" v-if="banned.length">
            <thead>
              <tr><th>Username</th><th>Banned by</th><th>Date</th><th>Actions</th></tr>
            </thead>
            <tbody>
              <tr v-for="u in banned" :key="u.id">
                <td>{{ u.username }}</td>
                <td>{{ u.bannedByUsername }}</td>
                <td>{{ formatDate(u.createdAt) }}</td>
                <td><button class="action-btn" @click="unbanMember(u.userId)">Unban</button></td>
              </tr>
            </tbody>
          </table>
          <p v-else class="hint">No banned users.</p>
        </div>

        <!-- INVITATIONS -->
        <div v-if="activeTab === 'invitations'">
          <div class="invite-row">
            <input v-model="inviteUsername" class="search" placeholder="Invite by username…" @keyup.enter="sendInvite" />
            <button class="action-btn primary" @click="sendInvite" :disabled="!inviteUsername.trim()">Send invite</button>
          </div>
          <p v-if="inviteSent" class="hint success">Invitation sent!</p>
          <p v-if="inviteError" class="hint error">{{ inviteError }}</p>
        </div>

        <!-- SETTINGS -->
        <div v-if="activeTab === 'settings'" class="settings-form">
          <label>Room name</label>
          <input v-model="roomName" class="field" />
          <label>Description</label>
          <input v-model="roomDescription" class="field" />
          <label>Visibility</label>
          <div class="radio-group">
            <label><input type="radio" v-model="roomVisibility" value="PUBLIC" /> Public</label>
            <label><input type="radio" v-model="roomVisibility" value="PRIVATE" /> Private</label>
          </div>
          <div class="settings-actions">
            <button class="action-btn primary" @click="saveSettings">Save changes</button>
            <button class="action-btn danger" @click="deleteRoom">Delete room</button>
          </div>
        </div>

      </div>
    </div>
  </div>
</template>

<style scoped>
.modal-overlay {
  position: fixed; inset: 0;
  background: rgba(0,0,0,0.6);
  display: flex; align-items: center; justify-content: center;
  z-index: 1000;
}
.modal {
  background: #1e1e2e;
  border: 1px solid #45475a;
  border-radius: 12px;
  width: min(680px, 95vw);
  max-height: 80vh;
  display: flex; flex-direction: column;
  overflow: hidden;
}
.modal-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #313244;
}
.modal-header h2 { margin: 0; font-size: 1.1rem; color: #cdd6f4; }
.close-btn { background: none; border: none; color: #6c7086; font-size: 1.1rem; cursor: pointer; }
.close-btn:hover { color: #cdd6f4; }

.tabs {
  display: flex; gap: 2px; padding: 10px 16px 0;
  border-bottom: 1px solid #313244;
}
.tab {
  background: none; border: none; color: #6c7086;
  padding: 6px 14px; cursor: pointer; font-size: 0.88rem;
  border-bottom: 2px solid transparent; margin-bottom: -1px;
  transition: color 0.15s; text-transform: capitalize;
}
.tab:hover { color: #cdd6f4; }
.tab.active { color: #89b4fa; border-bottom-color: #89b4fa; }

.tab-content { flex: 1; overflow-y: auto; padding: 16px 20px; }

.search {
  width: 100%; padding: 7px 10px;
  background: #313244; border: 1px solid #45475a;
  border-radius: 6px; color: #cdd6f4; font-size: 0.88rem;
  outline: none; margin-bottom: 12px;
  box-sizing: border-box;
}
.search:focus { border-color: #89b4fa; }

.member-table { width: 100%; border-collapse: collapse; font-size: 0.88rem; }
.member-table th { color: #6c7086; font-weight: 600; text-align: left; padding: 6px 8px; border-bottom: 1px solid #313244; }
.member-table td { padding: 7px 8px; color: #cdd6f4; border-bottom: 1px solid #1e1e2e; }
.member-table tr:hover td { background: rgba(255,255,255,0.02); }

.actions { display: flex; gap: 6px; }
.action-btn {
  background: #313244; border: 1px solid #45475a;
  color: #cdd6f4; padding: 3px 10px; border-radius: 5px;
  font-size: 0.8rem; cursor: pointer; transition: background 0.1s;
}
.action-btn:hover { background: #45475a; }
.action-btn:disabled { opacity: 0.4; cursor: default; }
.action-btn.danger { border-color: #f38ba8; color: #f38ba8; }
.action-btn.danger:hover { background: rgba(243,139,168,0.15); }
.action-btn.primary { background: #89b4fa; color: #1e1e2e; border-color: #89b4fa; font-weight: 600; }
.action-btn.primary:hover { background: #74c7ec; }

.hint { font-size: 0.85rem; margin-bottom: 10px; color: #6c7086; }
.hint.success { color: #a6e3a1; }
.hint.error { color: #f38ba8; }

.invite-row { display: flex; gap: 8px; margin-bottom: 8px; }
.invite-row .search { margin-bottom: 0; flex: 1; }

.settings-form { display: flex; flex-direction: column; gap: 8px; }
.settings-form label { font-size: 0.85rem; color: #a6adc8; margin-top: 6px; }
.field {
  padding: 7px 10px; background: #313244; border: 1px solid #45475a;
  border-radius: 6px; color: #cdd6f4; font-size: 0.9rem; outline: none;
}
.field:focus { border-color: #89b4fa; }
.radio-group { display: flex; gap: 16px; align-items: center; }
.radio-group label { display: flex; align-items: center; gap: 6px; color: #cdd6f4; font-size: 0.9rem; cursor: pointer; margin-top: 0; }
.settings-actions { display: flex; justify-content: space-between; margin-top: 12px; }
</style>
