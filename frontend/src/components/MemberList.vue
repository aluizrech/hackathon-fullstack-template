<script setup>
import { ref, computed } from 'vue'
import { chatStore } from '../store/chat'
import { presenceStore } from '../store/presence'
import ManageRoomModal from './ManageRoomModal.vue'
import PresenceIndicator from './PresenceIndicator.vue'

const showManageModal = ref(false)

const room = computed(() => chatStore.currentRoom)
const members = computed(() => chatStore.currentMembers)

function memberStatus(m) {
  if (m.userId) return presenceStore.get(m.userId)
  return (m.status || 'offline').toUpperCase()
}

const onlineMembers = computed(() => members.value.filter(m => memberStatus(m) === 'ONLINE'))
const afkMembers = computed(() => members.value.filter(m => memberStatus(m) === 'AFK'))
const offlineMembers = computed(() => members.value.filter(m => !['ONLINE','AFK'].includes(memberStatus(m))))

const isAdmin = computed(() => room.value?.admin ?? false)
</script>

<template>
  <div class="member-list" v-if="room">
    <div class="panel-header">
      <span class="panel-title">{{ room.type === 'public' ? '🌐' : '🔒' }} {{ room.name }}</span>
      <button v-if="isAdmin" class="manage-btn" @click="showManageModal = true" title="Manage room">⚙️</button>
    </div>

    <div class="room-meta">
      <p class="description">{{ room.description }}</p>
      <div class="room-info">
        <span>Owner: <strong>{{ room.ownerUsername }}</strong></span>
      </div>
    </div>

    <button v-if="isAdmin" class="invite-btn" @click="showManageModal = true">+ Invite user</button>

    <div class="section" v-if="onlineMembers.length">
      <div class="section-header">Online — {{ onlineMembers.length }}</div>
      <div v-for="m in onlineMembers" :key="m.id" class="member">
        <PresenceIndicator :userId="m.userId" status="ONLINE" />
        <span class="username">{{ m.username }}</span>
        <span v-if="m.role !== 'member'" class="role">{{ m.role }}</span>
      </div>
    </div>

    <div class="section" v-if="afkMembers.length">
      <div class="section-header">AFK — {{ afkMembers.length }}</div>
      <div v-for="m in afkMembers" :key="m.id" class="member">
        <PresenceIndicator :userId="m.userId" status="AFK" />
        <span class="username">{{ m.username }}</span>
        <span v-if="m.role !== 'member'" class="role">{{ m.role }}</span>
      </div>
    </div>

    <div class="section" v-if="offlineMembers.length">
      <div class="section-header">Offline — {{ offlineMembers.length }}</div>
      <div v-for="m in offlineMembers" :key="m.id" class="member offline">
        <PresenceIndicator :userId="m.userId" status="OFFLINE" />
        <span class="username">{{ m.username }}</span>
        <span v-if="m.role !== 'member'" class="role">{{ m.role }}</span>
      </div>
    </div>

    <ManageRoomModal
      v-if="showManageModal"
      :roomId="room.id"
      @close="showManageModal = false"
    />
  </div>
</template>

<style scoped>
.member-list {
  display: flex; flex-direction: column;
  flex: 1; overflow: hidden;
}

.panel-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 14px;
  border-bottom: 1px solid #313244;
  flex-shrink: 0;
}
.panel-title {
  font-size: 0.9rem; font-weight: 700; color: #cdd6f4;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.manage-btn {
  background: none; border: none; font-size: 1rem; cursor: pointer;
  padding: 3px; border-radius: 4px;
}
.manage-btn:hover { background: #313244; }

.room-meta {
  padding: 10px 14px;
  border-bottom: 1px solid #313244;
  flex-shrink: 0;
}
.description { margin: 0 0 6px; color: #a6adc8; font-size: 0.82rem; line-height: 1.4; }
.room-info { font-size: 0.8rem; color: #6c7086; }
.room-info strong { color: #89b4fa; }

.invite-btn {
  margin: 8px 14px;
  background: #313244; border: 1px dashed #45475a;
  color: #89b4fa; font-size: 0.82rem; padding: 5px 10px;
  border-radius: 6px; cursor: pointer; text-align: center;
  transition: background 0.1s;
}
.invite-btn:hover { background: #45475a; }

.section { padding: 4px 0; overflow-y: auto; }

.section-header {
  padding: 4px 14px;
  font-size: 0.72rem; font-weight: 700; text-transform: uppercase;
  color: #6c7086; letter-spacing: 0.05em;
}

.member {
  display: flex; align-items: center; gap: 7px;
  padding: 4px 14px; border-radius: 4px; cursor: default;
}
.member:hover { background: rgba(255,255,255,0.04); }
.member.offline { opacity: 0.5; }

.dot {
  width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0;
}
.dot.online { background: #a6e3a1; }
.dot.afk { background: #f9e2af; }
.dot.offline { background: #585b70; }

.username { font-size: 0.88rem; color: #cdd6f4; flex: 1; }
.role {
  font-size: 0.7rem; color: #89b4fa; background: rgba(137,180,250,0.12);
  padding: 1px 5px; border-radius: 3px; font-weight: 600;
}
</style>
