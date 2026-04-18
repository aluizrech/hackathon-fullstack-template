<script setup>
import { ref, computed } from 'vue'
import { chatStore } from '../store/chat'
import { friendsStore } from '../store/friends'
import { presenceStore } from '../store/presence'
import PresenceIndicator from './PresenceIndicator.vue'

function dmUnread(userId) {
  return chatStore.getDmUnreadForUser(userId)
}

const collapsed = ref(false)

const contacts = computed(() => friendsStore.friends)

function select(userId) {
  chatStore.selectContact(userId)
}

function contactStatus(contact) {
  return presenceStore.get(contact.userId).toLowerCase()
}
</script>

<template>
  <div class="contact-list">
    <div class="group-header" @click="collapsed = !collapsed">
      <span class="chevron">{{ collapsed ? '▶' : '▼' }}</span>
      <span>Contacts</span>
    </div>

    <template v-if="!collapsed">
      <div
        v-for="contact in contacts"
        :key="contact.userId"
        :class="['contact-item', { active: chatStore.currentChat?.contactId === contact.userId }]"
        @click="select(contact.userId)"
      >
        <PresenceIndicator :userId="contact.userId" />
        <span class="username" :class="contactStatus(contact)">{{ contact.username }}</span>
        <span v-if="dmUnread(contact.userId)" class="badge">{{ dmUnread(contact.userId) }}</span>
        <span v-else-if="contactStatus(contact) === 'afk'" class="afk-label">AFK</span>
      </div>
      <div v-if="contacts.length === 0" class="empty">No contacts yet.</div>
    </template>
  </div>
</template>

<style scoped>
.contact-list { display: flex; flex-direction: column; }

.group-header {
  display: flex; align-items: center; gap: 6px;
  padding: 5px 14px; cursor: pointer;
  font-size: 0.8rem; color: #a6adc8; font-weight: 600;
  user-select: none;
}
.group-header:hover { background: rgba(255,255,255,0.03); }
.chevron { font-size: 0.65rem; color: #6c7086; width: 10px; }

.contact-item {
  display: flex; align-items: center; gap: 7px;
  padding: 5px 14px; cursor: pointer; border-radius: 4px; margin: 1px 4px;
}
.contact-item:hover { background: rgba(255,255,255,0.05); }
.contact-item.active { background: rgba(137,180,250,0.15); }

.username { flex: 1; font-size: 0.88rem; color: #cdd6f4; }
.username.offline { color: #6c7086; }
.username.afk { color: #a6adc8; }

.afk-label { font-size: 0.68rem; color: #f9e2af; }
.badge {
  background: #f38ba8; color: #1e1e2e;
  font-size: 0.7rem; font-weight: 700;
  padding: 1px 5px; border-radius: 9px;
  min-width: 16px; text-align: center;
}
.empty { padding: 5px 14px; font-size: 0.82rem; color: #6c7086; }
</style>
