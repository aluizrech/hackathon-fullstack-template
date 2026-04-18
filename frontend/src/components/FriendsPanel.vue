<script setup>
import { ref } from 'vue'
import { friendsStore } from '../store/friends'
import { chatStore } from '../store/chat'
import AddFriendModal from './AddFriendModal.vue'
import PresenceIndicator from './PresenceIndicator.vue'

const showAddFriend = ref(false)

function dmUnread(userId) {
  return chatStore.getDmUnreadForUser(userId)
}

function openDM(friend) {
  chatStore.selectContact(friend.userId)
}

async function removeFriend(f) {
  if (!confirm(`Remove ${f.username} from friends?`)) return
  try { await friendsStore.removeFriend(f.friendshipId) } catch (e) { alert(e.message) }
}

async function banFromFriends(f) {
  if (!confirm(`Ban ${f.username}? This will end the friendship and block all contact.`)) return
  try { await friendsStore.banUser(f.userId) } catch (e) { alert(e.message) }
}

async function unban(b) {
  try { await friendsStore.unbanUser(b.bannedUserId) } catch (e) { alert(e.message) }
}
</script>

<template>
  <div class="friends-panel">
    <div class="panel-header">
      <span class="title">Friends</span>
      <div class="header-actions">
        <button class="icon-btn" @click="showAddFriend = true" title="Add friend">+</button>
      </div>
    </div>

    <div class="section-header">
      Friends ({{ friendsStore.friends.length }})
    </div>

    <div v-if="!friendsStore.friends.length" class="empty">
      No friends yet. Add someone!
    </div>

    <div
      v-for="f in friendsStore.friends"
      :key="f.friendshipId"
      :class="['friend-item', { active: chatStore.currentChat?.contactId === f.userId }]"
    >
      <PresenceIndicator :userId="f.userId" />
      <span class="f-username">{{ f.username }}</span>
      <span v-if="dmUnread(f.userId)" class="badge">{{ dmUnread(f.userId) }}</span>
      <div class="f-actions">
        <button class="action-btn" @click="openDM(f)" title="Message">Chat</button>
        <button class="action-btn danger" @click="removeFriend(f)" title="Remove friend">Remove</button>
        <button class="action-btn danger" @click="banFromFriends(f)" title="Ban user">Ban</button>
      </div>
    </div>

    <template v-if="friendsStore.bans.length">
      <div class="section-header" style="margin-top:10px">Blocked ({{ friendsStore.bans.length }})</div>
      <div v-for="b in friendsStore.bans" :key="b.id" class="friend-item banned">
        <span class="f-username">{{ b.bannedUsername }}</span>
        <button class="action-btn" @click="unban(b)" title="Unban">Unban</button>
      </div>
    </template>

    <AddFriendModal v-if="showAddFriend" @close="showAddFriend = false" />
  </div>
</template>

<style scoped>
.friends-panel { display: flex; flex-direction: column; }

.panel-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 8px 14px 4px;
}
.title { font-size: 0.72rem; font-weight: 700; text-transform: uppercase; letter-spacing: 0.06em; color: #6c7086; }
.header-actions { display: flex; gap: 4px; align-items: center; }
.icon-btn {
  background: none; border: none; color: #6c7086; cursor: pointer;
  font-size: 0.9rem; padding: 3px 6px; border-radius: 4px; position: relative;
}
.icon-btn:hover { background: #313244; color: #cdd6f4; }

.section-header {
  padding: 4px 14px;
  font-size: 0.72rem; font-weight: 700; text-transform: uppercase;
  color: #6c7086; letter-spacing: 0.05em;
}
.empty { padding: 8px 14px; font-size: 0.82rem; color: #6c7086; }

.friend-item {
  display: flex; align-items: center; gap: 7px;
  padding: 5px 14px; border-radius: 4px; margin: 1px 4px;
  transition: background 0.1s;
}
.friend-item:hover { background: rgba(255,255,255,0.04); }
.friend-item.active { background: rgba(137,180,250,0.15); }
.friend-item.banned { opacity: 0.6; }

.f-username { flex: 1; font-size: 0.88rem; color: #cdd6f4; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.f-actions { display: flex; gap: 3px; opacity: 0; transition: opacity 0.1s; }
.friend-item:hover .f-actions { opacity: 1; }
.friend-item.active .f-actions { opacity: 1; }

.badge {
  background: #f38ba8; color: #1e1e2e;
  font-size: 0.7rem; font-weight: 700;
  padding: 1px 5px; border-radius: 9px;
  min-width: 16px; text-align: center; flex-shrink: 0;
}

.action-btn {
  background: none; border: none; cursor: pointer; font-size: 0.78rem;
  padding: 2px 5px; border-radius: 4px; color: #a6adc8;
}
.action-btn:hover { background: #313244; color: #cdd6f4; }
.action-btn.danger:hover { color: #f38ba8; }
</style>
