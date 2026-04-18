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

export const messagesApi = {
  getMessages: (chatId, beforeId, limit = 50) => {
    const params = new URLSearchParams({ chatId, limit })
    if (beforeId != null) params.set('beforeId', beforeId)
    return req('GET', `/api/messages?${params}`)
  },
  send: (chatId, content, replyToId, clientId, attachmentIds = []) =>
    req('POST', '/api/messages', { chatId, content, replyToId, clientId, attachmentIds }),
  edit: (messageId, content) =>
    req('PUT', `/api/messages/${messageId}`, { content }),
  delete: (messageId) =>
    req('DELETE', `/api/messages/${messageId}`),
  markRead: (chatId) =>
    req('POST', `/api/messages/${chatId}/read`),
  getUnreadCounts: () =>
    req('GET', '/api/messages/unread'),
}
