import SockJS from 'sockjs-client'
import Stomp from 'stompjs'
import { chatStore } from '../store/chat'
import { friendsStore } from '../store/friends'
import { roomsStore } from '../store/rooms'
import { authStore } from '../store/auth'
import { presenceStore } from '../store/presence'
import { API_BASE_URL } from '../config/api'

export function subscribeToChat(backendChatId) {
  if (!connected || chatSubs[backendChatId]) return
  chatSubs[backendChatId] = stompClient.subscribe(`/topic/chat.${backendChatId}`, (frame) => {
    try {
      const { type, data } = JSON.parse(frame.body)
      chatStore.handleChatEvent(backendChatId, type, data)
    } catch {}
  })
  chatStore.addSubscribedChat(backendChatId)
}

export function unsubscribeFromChat(backendChatId) {
  if (chatSubs[backendChatId]) {
    chatSubs[backendChatId].unsubscribe()
    delete chatSubs[backendChatId]
  }
}

let stompClient = null
let reconnectTimer = null
let connected = false
const roomSubs = {}
const chatSubs = {}

export const wsState = { connected: false }

export function subscribeToRoom(roomId) {
  if (!connected || roomSubs[roomId]) return
  roomSubs[roomId] = stompClient.subscribe(`/topic/room.${roomId}`, (frame) => {
    try {
      const { type, data } = JSON.parse(frame.body)
      roomsStore.handleRoomEvent(type, data)
    } catch {}
  })
}

export function unsubscribeFromRoom(roomId) {
  if (roomSubs[roomId]) {
    roomSubs[roomId].unsubscribe()
    delete roomSubs[roomId]
  }
}

export function connect() {
  if (connected) return

  const socket = new SockJS(`${API_BASE_URL}/ws`)
  stompClient = Stomp.over(socket)
  stompClient.debug = null

  const headers = authStore.token ? { Authorization: `Bearer ${authStore.token}` } : {}

  stompClient.connect(headers, () => {
    connected = true
    wsState.connected = true
    clearTimeout(reconnectTimer)

    stompClient.subscribe('/topic/messages', (frame) => {
      try {
        const msg = JSON.parse(frame.body)
        chatStore.injectMessage(msg)
      } catch {}
    })

    stompClient.subscribe('/topic/presence', (frame) => {
      try {
        const { userId, status } = JSON.parse(frame.body)
        presenceStore.update(userId, status)
      } catch {}
    })

    stompClient.subscribe('/user/queue/notifications', (frame) => {
      try {
        const payload = JSON.parse(frame.body)
        if (payload.type === 'ROOM_INVITATION') {
          roomsStore.handleRoomEvent(payload.type, payload.data)
          return
        }
        if (payload.type?.startsWith('FRIEND_') || payload.type === 'USER_BANNED') {
          friendsStore.handleNotification(payload.type, payload.data)
          return
        }
        chatStore.handleNotification(payload)
      } catch {}
    })

    roomsStore.myRooms.forEach(r => subscribeToRoom(r.id))
  }, () => {
    connected = false
    wsState.connected = false
    Object.keys(roomSubs).forEach(id => delete roomSubs[id])
    reconnectTimer = setTimeout(connect, 5000)
  })
}

export function disconnect() {
  clearTimeout(reconnectTimer)
  if (stompClient && connected) stompClient.disconnect()
  connected = false
  wsState.connected = false
}

export function sendChatMessage(chatId, text, replyToId = null, attachments = []) {
  if (!stompClient || !connected) return
  stompClient.send('/app/chat.send', {}, JSON.stringify({ chatId, text, replyToId, attachments }))
}

export function sendPresence(status) {
  if (!stompClient || !connected) return
  stompClient.send('/app/presence', {}, JSON.stringify({ status }))
}
