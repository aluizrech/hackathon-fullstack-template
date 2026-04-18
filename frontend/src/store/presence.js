import { reactive } from 'vue'

// Map of userId -> 'ONLINE' | 'AFK' | 'OFFLINE'
export const presenceStore = reactive({
  statuses: {},

  update(userId, status) {
    this.statuses[userId] = status
  },

  get(userId) {
    return this.statuses[userId] || 'OFFLINE'
  },

  getCss(userId) {
    const s = this.get(userId)
    if (s === 'ONLINE') return 'online'
    if (s === 'AFK') return 'afk'
    return 'offline'
  },
})
