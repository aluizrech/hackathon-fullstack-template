import { authStore } from '../store/auth'
import { API_BASE_URL } from '../config/api'

const BASE = API_BASE_URL

function headers() {
  return { 'Content-Type': 'application/json', Authorization: `Bearer ${authStore.token}` }
}

export const sessionsApi = {
  async updateActivity() {
    if (!authStore.token) return
    await fetch(`${BASE}/api/sessions/activity`, { method: 'POST', headers: headers() }).catch(() => {})
  },

  async getActiveSessions() {
    const res = await fetch(`${BASE}/api/sessions`, { headers: headers() })
    if (!res.ok) throw new Error('Failed to load sessions')
    return res.json()
  },

  async logoutSession(id) {
    const res = await fetch(`${BASE}/api/sessions/${id}`, { method: 'DELETE', headers: headers() })
    if (!res.ok) throw new Error('Failed to logout session')
  },

  async getUserPresence(userId) {
    const res = await fetch(`${BASE}/api/users/${userId}/presence`, { headers: headers() })
    if (!res.ok) throw new Error('Failed to get presence')
    return res.json()
  },
}
