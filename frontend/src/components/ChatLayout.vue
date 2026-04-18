<script setup>
import { ref, computed, watch, onMounted, nextTick } from 'vue'
import { chatStore } from '../store/chat'
import { friendsStore } from '../store/friends'
import { roomsStore } from '../store/rooms'
import { subscribeToRoom, subscribeToChat, unsubscribeFromRoom, unsubscribeFromChat } from '../services/websocket'
import ChatHeader from './ChatHeader.vue'
import MessageList from './MessageList.vue'
import MessageInput from './MessageInput.vue'
import RoomList from './RoomList.vue'
import MemberList from './MemberList.vue'
import FriendsPanel from './FriendsPanel.vue'

onMounted(async () => {
  await Promise.all([
    friendsStore.load(),
    roomsStore.loadMyRooms(),
    roomsStore.loadPendingInvitations(),
  ])
  roomsStore.myRooms.forEach(r => subscribeToRoom(r.id))
  // Pre-fetch room chatIds so loadUnreadCounts can map them
  await Promise.all(
    roomsStore.myRooms.map(r =>
      import('../services/chatsApi').then(({ chatsApi }) =>
        chatsApi.getRoomChat(r.id)
          .then(chat => { chatStore.backendChatIds[r.id] = chat.id })
          .catch(() => {})
      )
    )
  )
  await chatStore.loadUnreadCounts()
})

watch(() => chatStore.currentChat?.backendChatId, (chatId) => {
  if (chatId) subscribeToChat(chatId)
})

watch(() => roomsStore.selfBannedRoomId, (roomId) => {
  if (!roomId) return
  const chatId = chatStore.backendChatIds[roomId]
  if (chatId) unsubscribeFromChat(chatId)
  unsubscribeFromRoom(roomId)
  if (chatStore.currentChat?.id === roomId) chatStore.currentChat = null
  roomsStore.selfBannedRoomId = null
})

const inRoom = computed(() => chatStore.currentChat?.type === 'room')
const inDM = computed(() => chatStore.currentChat?.type === 'dm')
const chatTitle = computed(() => {
  if (inRoom.value) return `# ${chatStore.currentRoom?.name}`
  if (inDM.value) return `@ ${chatStore.currentContact?.username}`
  return null
})
</script>

<template>
  <div class="chat-layout">
    <ChatHeader />

    <div class="chat-body">
      <!-- Left sidebar -->
      <aside class="left-sidebar">
        <div v-if="inRoom" class="sidebar-room-mode">
          <div class="compact-rooms">
            <RoomList :compact="true" />
          </div>
          <div class="sidebar-divider"></div>
          <MemberList />
        </div>

        <div v-else class="sidebar-default">
          <RoomList />
          <FriendsPanel />
        </div>
      </aside>

      <!-- Main chat area -->
      <div class="main-area">
        <div v-if="chatTitle" class="chat-title-bar">
          <span class="chat-title">{{ chatTitle }}</span>
          <span v-if="inRoom && chatStore.currentRoom?.description" class="chat-desc">
            — {{ chatStore.currentRoom.description }}
          </span>
        </div>
        <MessageList />
        <MessageInput v-if="chatStore.currentChat" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.chat-layout {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #181825;
  color: #cdd6f4;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
  overflow: hidden;
}

.chat-body {
  display: flex;
  flex: 1;
  min-height: 0;
}

/* Left sidebar */
.left-sidebar {
  width: 260px;
  flex-shrink: 0;
  background: #1e1e2e;
  border-right: 1px solid #313244;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.sidebar-room-mode {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}

.compact-rooms {
  flex-shrink: 0;
  border-bottom: 1px solid #313244;
  overflow-y: auto;
  max-height: 240px;
}

.sidebar-divider { flex-shrink: 0; }

.sidebar-default {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow-y: auto;
}

/* Main area */
.main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.chat-title-bar {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 10px 16px;
  border-bottom: 1px solid #313244;
  background: #1e1e2e;
  flex-shrink: 0;
}
.chat-title { font-size: 1rem; font-weight: 700; color: #cdd6f4; }
.chat-desc { font-size: 0.82rem; color: #6c7086; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
