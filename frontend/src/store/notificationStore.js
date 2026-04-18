import { ref, computed, reactive } from 'vue'
import { friendsStore } from './friends'
import { roomsStore } from './rooms'

const STORAGE_KEY = 'notif_read_at'

function loadReadAt() {
  try { return parseInt(localStorage.getItem(STORAGE_KEY) || '0', 10) } catch { return 0 }
}

const readAt = ref(loadReadAt())

const all = computed(() => {
  const requests = friendsStore.incoming.map(r => ({
    kind: 'friend',
    id: `fr-${r.id}`,
    data: r,
    ts: r.createdAt ? new Date(r.createdAt).getTime() : 0,
  }))
  const invites = roomsStore.pendingInvitations.map(i => ({
    kind: 'room',
    id: `ri-${i.roomId}`,
    data: i,
    ts: i.createdAt ? new Date(i.createdAt).getTime() : 0,
  }))
  return [...requests, ...invites].sort((a, b) => b.ts - a.ts)
})

const unreadCount = computed(() => all.value.filter(n => isNaN(n.ts) || n.ts > readAt.value).length)

// reactive() auto-unwraps refs, so consumers use notificationStore.all (not .value)
export const notificationStore = reactive({
  all,
  unreadCount,
  readAt,
  markRead() {
    readAt.value = Date.now()
    try { localStorage.setItem(STORAGE_KEY, String(readAt.value)) } catch {}
  },
})
