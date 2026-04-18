import { authStore } from '../store/auth'
import { API_BASE_URL } from '../config/api'

async function req(method, path, body) {
  const headers = { 'Content-Type': 'application/json' }
  if (authStore.token) headers['Authorization'] = `Bearer ${authStore.token}`
  const res = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })
  if (res.status === 204) return null
  const data = await res.json().catch(() => ({}))
  if (!res.ok) {
    const err = new Error(data.message || data.detail || data.error || 'Request failed')
    err.status = res.status
    throw err
  }
  return data
}

export const friendsApi = {
  sendRequest: (username, message) => req('POST', '/api/friends/request', { username, message }),
  acceptRequest: (id) => req('POST', `/api/friends/request/${id}/accept`),
  rejectRequest: (id) => req('POST', `/api/friends/request/${id}/reject`),
  cancelRequest: (id) => req('DELETE', `/api/friends/request/${id}`),
  listFriends: () => req('GET', '/api/friends'),
  listRequests: () => req('GET', '/api/friends/requests'),
  removeFriend: (friendshipId) => req('DELETE', `/api/friends/${friendshipId}`),
  banUser: (userId) => req('POST', '/api/friends/ban', { userId }),
  unbanUser: (userId) => req('DELETE', `/api/friends/ban/${userId}`),
  listBans: () => req('GET', '/api/friends/ban'),
  canMessage: (userId) => req('GET', `/api/friends/can-message/${userId}`),
}
