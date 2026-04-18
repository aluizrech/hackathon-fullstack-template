import { API_BASE_URL } from '../config/api'
import { authStore } from '../store/auth'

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

export const profileApi = {
  getProfile: () => req('GET', '/api/users/me'),
  changePassword: (currentPassword, newPassword) =>
    req('PUT', '/api/users/me/password', { currentPassword, newPassword }),
  deleteAccount: (password) =>
    req('DELETE', '/api/users/me', { password }),
}
