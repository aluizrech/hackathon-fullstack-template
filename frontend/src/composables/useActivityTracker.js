import { onMounted, onUnmounted } from 'vue'
import { sessionsApi } from '../services/sessionsApi'
import { authStore } from '../store/auth'

const THROTTLE_MS = 10_000

export function useActivityTracker() {
  let lastSent = 0

  function onActivity() {
    if (!authStore.token) return
    const now = Date.now()
    if (now - lastSent < THROTTLE_MS) return
    lastSent = now
    sessionsApi.updateActivity()
  }

  onMounted(() => {
    window.addEventListener('mousemove', onActivity, { passive: true })
    window.addEventListener('keydown', onActivity, { passive: true })
    window.addEventListener('click', onActivity, { passive: true })
    window.addEventListener('touchstart', onActivity, { passive: true })

    // Initial ping so the session is marked active on page load
    sessionsApi.updateActivity()
    lastSent = Date.now()
  })

  onUnmounted(() => {
    window.removeEventListener('mousemove', onActivity)
    window.removeEventListener('keydown', onActivity)
    window.removeEventListener('click', onActivity)
    window.removeEventListener('touchstart', onActivity)
  })
}
