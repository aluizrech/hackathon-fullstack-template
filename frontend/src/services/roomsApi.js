import { authStore } from '../store/auth'
import { API_BASE_URL } from '../config/api'

function headers() {
  return { 'Content-Type': 'application/json', Authorization: `Bearer ${authStore.token}` }
}

async function req(method, path, body) {
  const res = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers: headers(),
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })
  if (res.status === 204) return null
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.message || 'Request failed')
  return data
}

export const roomsApi = {
  createRoom: (name, description, visibility) =>
    req('POST', '/api/rooms', { name, description, visibility }),
  getPublicRooms: (search = '') =>
    req('GET', `/api/rooms/public?search=${encodeURIComponent(search)}`),
  getMyRooms: () => req('GET', '/api/rooms/my'),
  getRoom: (id) => req('GET', `/api/rooms/${id}`),
  joinRoom: (id) => req('POST', `/api/rooms/${id}/join`),
  leaveRoom: (id) => req('POST', `/api/rooms/${id}/leave`),
  deleteRoom: (id) => req('DELETE', `/api/rooms/${id}`),
  updateRoom: (id, data) => req('PATCH', `/api/rooms/${id}`, data),
  getMembers: (id) => req('GET', `/api/rooms/${id}/members`),
  getBanned: (id) => req('GET', `/api/rooms/${id}/banned`),
  removeMember: (roomId, userId) => req('POST', `/api/rooms/${roomId}/members/${userId}/ban`),
  unbanUser: (roomId, userId) => req('DELETE', `/api/rooms/${roomId}/bans/${userId}`),
  grantAdmin: (roomId, userId) => req('POST', `/api/rooms/${roomId}/admins/${userId}`),
  revokeAdmin: (roomId, userId) => req('DELETE', `/api/rooms/${roomId}/admins/${userId}`),
  inviteUser: (roomId, username) => req('POST', `/api/rooms/${roomId}/invite`, { username }),
  acceptInvitation: (roomId) => req('POST', `/api/rooms/${roomId}/invite/accept`),
  declineInvitation: (roomId) => req('POST', `/api/rooms/${roomId}/invite/decline`),
  getPendingInvitations: () => req('GET', '/api/rooms/invitations/pending'),
}
