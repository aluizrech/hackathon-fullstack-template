import { authStore } from '../store/auth'
import { API_BASE_URL } from '../config/api'

function headers() {
  return { 'Content-Type': 'application/json', Authorization: `Bearer ${authStore.token}` }
}

async function req(method, path) {
  const res = await fetch(`${API_BASE_URL}${path}`, { method, headers: headers() })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.message || 'Request failed')
  return data
}

export const chatsApi = {
  getRoomChat: (roomId) => req('POST', `/api/chats/room/${roomId}`),
  getDmChat: (userId) => req('POST', `/api/chats/dm/${userId}`),
}
