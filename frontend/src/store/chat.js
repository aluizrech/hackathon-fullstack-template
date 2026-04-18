import { reactive } from 'vue'
import { roomsStore } from './rooms'
import { friendsStore } from './friends'
import { authStore } from './auth'
import { chatsApi } from '../services/chatsApi'
import { messagesApi } from '../services/messagesApi'
import { attachmentsApi } from '../services/attachmentsApi'

function uuid() {
  return Math.random().toString(36).slice(2) + Date.now().toString(36)
}

export const chatStore = reactive({
  // messages keyed by backend numeric chatId
  messages: {},
  // map from local key (roomId or 'dm-userId') -> backend chatId
  backendChatIds: {},
  // unread counts for DM chats keyed by backendChatId
  dmUnreads: {},
  // chats we have an active /topic/chat.{id} subscription for
  subscribedChatIds: new Set(),
  currentChat: null,  // { type, id (local key), backendChatId, contactId? }
  replyTo: null,
  editingMessage: null,
  adminModal: null,
  // track oldest loaded message per chatId for infinite scroll
  hasMore: {},

  get currentRoom() {
    if (!this.currentChat || this.currentChat.type !== 'room') return null
    return roomsStore.selectedRoom
  },

  get currentContact() {
    if (!this.currentChat || this.currentChat.type !== 'dm') return null
    return friendsStore.friends.find(f => f.userId === this.currentChat.contactId) ?? null
  },

  get currentMessages() {
    if (!this.currentChat?.backendChatId) return []
    return (this.messages[this.currentChat.backendChatId] ?? []).filter(m => !m.deleted)
  },

  get currentMembers() {
    if (!this.currentChat || this.currentChat.type !== 'room') return []
    return roomsStore.selectedMembers
  },

  get currentBanned() {
    if (!this.currentChat || this.currentChat.type !== 'room') return []
    return roomsStore.selectedBanned
  },

  get totalUnread() {
    const roomUnread = roomsStore.myRooms.reduce((s, r) => s + (r.unreadCount || 0), 0)
    const dmUnread = Object.values(this.dmUnreads).reduce((s, n) => s + n, 0)
    return roomUnread + dmUnread
  },

  getUnreadForChat(backendChatId) {
    // For room chats, look up via roomsStore; for DMs, use dmUnreads
    const roomEntry = roomsStore.myRooms.find(r => this.backendChatIds[r.id] === backendChatId)
    if (roomEntry) return roomEntry.unreadCount || 0
    return this.dmUnreads[backendChatId] || 0
  },

  getDmUnreadForUser(userId) {
    const chatId = this.backendChatIds[`dm-${userId}`]
    return chatId ? (this.dmUnreads[chatId] || 0) : 0
  },

  async loadUnreadCounts() {
    try {
      const counts = await messagesApi.getUnreadCounts()
      counts.forEach(({ chatId, unreadCount, friendUserId }) => {
        // Find if this is a room chat
        const room = roomsStore.myRooms.find(r => this.backendChatIds[r.id] === chatId)
        if (room) {
          room.unreadCount = unreadCount
        } else {
          if (friendUserId != null) this.backendChatIds[`dm-${friendUserId}`] = chatId
          this.dmUnreads[chatId] = unreadCount
        }
      })
    } catch (e) {
      console.error('Failed to load unread counts', e)
    }
  },

  async selectRoom(roomId) {
    this.replyTo = null
    this.editingMessage = null
    roomsStore.selectRoom(roomId)

    try {
      const chat = await chatsApi.getRoomChat(roomId)
      const chatId = chat.id
      this.backendChatIds[roomId] = chatId
      this.currentChat = { type: 'room', id: roomId, backendChatId: chatId }
      if (!this.messages[chatId]) this.messages[chatId] = []

      // Reset unread
      const room = roomsStore.myRooms.find(r => r.id === roomId)
      if (room) room.unreadCount = 0

      await this._loadMessages(chatId, true)
      messagesApi.markRead(chatId).catch(() => {})
    } catch (e) {
      console.error('Failed to open room chat', e)
    }
  },

  async selectContact(userId) {
    this.replyTo = null
    this.editingMessage = null
    const dmKey = `dm-${userId}`

    try {
      const chat = await chatsApi.getDmChat(userId)
      const chatId = chat.id
      this.backendChatIds[dmKey] = chatId
      this.currentChat = { type: 'dm', id: dmKey, backendChatId: chatId, contactId: userId }
      if (!this.messages[chatId]) this.messages[chatId] = []

      this.dmUnreads[chatId] = 0
      await this._loadMessages(chatId, true)
      messagesApi.markRead(chatId).catch(() => {})
    } catch (e) {
      console.error('Failed to open DM', e)
    }
  },

  async _loadMessages(chatId, reset = false) {
    try {
      const msgs = await messagesApi.getMessages(chatId, null, 50)
      this.messages[chatId] = msgs
      this.hasMore[chatId] = msgs.length === 50
    } catch (e) {
      console.error('Failed to load messages', e)
    }
  },

  async loadMoreMessages() {
    const chatId = this.currentChat?.backendChatId
    if (!chatId || !this.hasMore[chatId]) return
    const msgs = this.messages[chatId] ?? []
    const oldestId = msgs.length > 0 ? msgs[0].id : null
    if (!oldestId) return
    try {
      const older = await messagesApi.getMessages(chatId, oldestId, 50)
      this.messages[chatId] = [...older, ...msgs]
      this.hasMore[chatId] = older.length === 50
    } catch (e) {
      console.error('Failed to load more messages', e)
    }
  },

  async sendMessage(text, files = []) {
    if (!this.currentChat?.backendChatId) return
    const chatId = this.currentChat.backendChatId
    const trimmed = (text || '').trim()
    if (!trimmed && files.length === 0) return

    const clientId = uuid()
    const replyToId = this.replyTo?.id ?? null

    // Optimistic add
    const pending = {
      id: null,
      clientId,
      chatId,
      senderId: authStore.user?.id,
      senderUsername: authStore.user?.username ?? 'You',
      content: trimmed,
      replyToId,
      replyToPreview: this.replyTo
        ? { senderUsername: this.replyTo.senderUsername, content: this.replyTo.content?.slice(0, 60) }
        : null,
      edited: false,
      deleted: false,
      createdAt: new Date().toISOString(),
      pending: true,
      attachments: [],
    }
    if (!this.messages[chatId]) this.messages[chatId] = []
    this.messages[chatId].push(pending)
    this.replyTo = null

    try {
      // Upload files first, collect attachment IDs
      const attachmentIds = []
      for (const file of files) {
        const att = await attachmentsApi.upload(chatId, file)
        attachmentIds.push(att.id)
      }

      await messagesApi.send(chatId, trimmed, replyToId, clientId, attachmentIds)
      // WS broadcast will replace the pending message via handleChatEvent
    } catch (e) {
      // Remove pending on failure
      const idx = this.messages[chatId].findIndex(m => m.clientId === clientId && m.pending)
      if (idx >= 0) this.messages[chatId].splice(idx, 1)
      console.error('Send failed', e)
    }

    if (this.currentChat.type === 'room') {
      const room = roomsStore.myRooms.find(r => r.id === this.currentChat.id)
      if (room) room.lastMessage = { content: trimmed, timestamp: new Date(), senderUsername: authStore.user?.username ?? 'You' }
    }
  },

  async editMessage(msgId, newText) {
    const msgs = this.messages[this.currentChat?.backendChatId]
    if (!msgs) return
    const msg = msgs.find(m => m.id === msgId)
    if (!msg) return
    const prev = msg.content
    msg.content = newText
    msg.edited = true
    this.editingMessage = null
    try {
      await messagesApi.edit(msgId, newText)
    } catch (e) {
      msg.content = prev
      msg.edited = false
      console.error('Edit failed', e)
    }
  },

  async deleteMessage(msgId, chatId) {
    const id = chatId || this.currentChat?.backendChatId
    const msgs = this.messages[id]
    if (!msgs) return
    const msg = msgs.find(m => m.id === msgId)
    if (!msg) return
    msg.deleted = true
    try {
      await messagesApi.delete(msgId)
    } catch (e) {
      msg.deleted = false
      console.error('Delete failed', e)
    }
  },

  handleChatEvent(chatId, type, data) {
    if (!this.messages[chatId]) this.messages[chatId] = []
    const msgs = this.messages[chatId]

    if (type === 'NEW_MESSAGE') {
      // Replace pending optimistic message if clientId matches
      const pendingIdx = data.clientId
        ? msgs.findIndex(m => m.clientId === data.clientId && m.pending)
        : -1
      if (pendingIdx >= 0) {
        msgs.splice(pendingIdx, 1, { ...data, pending: false })
      } else if (!msgs.find(m => m.id === data.id)) {
        msgs.push({ ...data, pending: false })
        // Increment unread if not current chat
        if (this.currentChat?.backendChatId !== chatId) {
          const room = roomsStore.myRooms.find(r => this.backendChatIds[r.id] === chatId)
          if (room) room.unreadCount = (room.unreadCount || 0) + 1
          else this.dmUnreads[chatId] = (this.dmUnreads[chatId] || 0) + 1
        }
      }
    }

    if (type === 'EDIT_MESSAGE') {
      const idx = msgs.findIndex(m => m.id === data.id)
      if (idx >= 0) Object.assign(msgs[idx], data)
    }

    if (type === 'DELETE_MESSAGE') {
      const idx = msgs.findIndex(m => m.id === (data.id ?? data))
      if (idx >= 0) msgs[idx].deleted = true
    }
  },

  addSubscribedChat(chatId) {
    this.subscribedChatIds.add(chatId)
  },

  handleNotification({ type, chatId, roomId, senderUserId }) {
    if (type === 'NEW_MESSAGE_NOTIFICATION') {
      // Skip: topic subscription already handles unread via handleChatEvent
      if (this.subscribedChatIds.has(chatId)) return
      if (this.currentChat?.backendChatId !== chatId) {
        if (roomId != null) {
          // Room message — find directly by roomId (no async map needed)
          const room = roomsStore.myRooms.find(r => r.id === roomId)
          if (room) {
            this.backendChatIds[room.id] = chatId  // populate mapping for future use
            room.unreadCount = (room.unreadCount || 0) + 1
          }
        } else if (senderUserId != null) {
          // DM message — senderUserId is the other user; populate mapping so badge shows
          const dmKey = `dm-${senderUserId}`
          this.backendChatIds[dmKey] = chatId
          this.dmUnreads[chatId] = (this.dmUnreads[chatId] || 0) + 1
        }
      }
    }
    if (type === 'CHAT_READ') {
      // Another session/tab marked this chat as read — mirror it
      if (roomId != null) {
        const room = roomsStore.myRooms.find(r => r.id === roomId)
        if (room) room.unreadCount = 0
      } else {
        this.dmUnreads[chatId] = 0
      }
    }
  },

  // Legacy injectMessage kept for compatibility during transition
  injectMessage(msg) {
    if (!msg.chatId) return
    this.handleChatEvent(msg.chatId, 'NEW_MESSAGE', msg)
  },

  openAdminModal(mode, roomId, targetUser = null) {
    this.adminModal = { mode, roomId, targetUser }
  },
  closeAdminModal() { this.adminModal = null },

  setReplyTo(msg) { this.replyTo = msg },
  clearReply() { this.replyTo = null },
  setEditingMessage(msg) { this.editingMessage = msg },
  clearEditing() { this.editingMessage = null },
})
