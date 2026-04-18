<script setup>
import { ref, onMounted } from 'vue'
import { profileApi } from '../services/profileApi'
import { authStore } from '../store/auth'
import { useRouter } from 'vue-router'

const emit = defineEmits(['close'])
const router = useRouter()

const profile = ref(null)
const loading = ref(true)
const error = ref(null)

// Password change
const currentPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const pwLoading = ref(false)
const pwError = ref(null)
const pwSuccess = ref(false)

// Delete account
const showDeleteConfirm = ref(false)
const deletePassword = ref('')
const deleteLoading = ref(false)
const deleteError = ref(null)

onMounted(async () => {
  try {
    profile.value = await profileApi.getProfile()
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
})

function formatDate(dt) {
  if (!dt) return '—'
  return new Date(dt).toLocaleString()
}

function formatDateShort(dt) {
  if (!dt) return '—'
  return new Date(dt).toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' })
}

async function changePassword() {
  pwError.value = null
  pwSuccess.value = false
  if (!currentPassword.value || !newPassword.value) {
    pwError.value = 'All fields are required'
    return
  }
  if (newPassword.value !== confirmPassword.value) {
    pwError.value = 'New passwords do not match'
    return
  }
  if (newPassword.value.length < 6) {
    pwError.value = 'New password must be at least 6 characters'
    return
  }
  pwLoading.value = true
  try {
    await profileApi.changePassword(currentPassword.value, newPassword.value)
    pwSuccess.value = true
    currentPassword.value = ''
    newPassword.value = ''
    confirmPassword.value = ''
  } catch (e) {
    pwError.value = e.message
  } finally {
    pwLoading.value = false
  }
}

async function deleteAccount() {
  deleteError.value = null
  if (!deletePassword.value) {
    deleteError.value = 'Password is required'
    return
  }
  deleteLoading.value = true
  try {
    await profileApi.deleteAccount(deletePassword.value)
    authStore.logout()
    router.push('/auth')
  } catch (e) {
    deleteError.value = e.message
    deleteLoading.value = false
  }
}
</script>

<template>
  <div class="profile-overlay" @click.self="$emit('close')">
    <div class="profile-modal">
      <div class="modal-header">
        <h2>My Profile</h2>
        <button class="close-btn" @click="$emit('close')">✕</button>
      </div>

      <div class="modal-body">
        <div v-if="loading" class="state-msg">Loading…</div>
        <div v-else-if="error" class="state-msg error">{{ error }}</div>

        <template v-else-if="profile">
          <!-- User info -->
          <section class="card">
            <div class="avatar-row">
              <div class="avatar">{{ profile.username[0].toUpperCase() }}</div>
              <div class="user-info">
                <div class="username">{{ profile.username }}</div>
                <div class="email">{{ profile.email }}</div>
                <div class="since">Member since {{ formatDateShort(profile.createdAt) }}</div>
              </div>
            </div>
          </section>

          <!-- Stats -->
          <section class="card">
            <h3 class="section-title">Statistics</h3>
            <div class="stats-grid">
              <div class="stat">
                <div class="stat-value">{{ profile.roomsCount }}</div>
                <div class="stat-label">Rooms</div>
              </div>
              <div class="stat">
                <div class="stat-value">{{ profile.messagesCount }}</div>
                <div class="stat-label">Messages</div>
              </div>
              <div class="stat">
                <div class="stat-value">{{ profile.friendsCount }}</div>
                <div class="stat-label">Friends</div>
              </div>
            </div>
          </section>

          <!-- Activity -->
          <section class="card">
            <h3 class="section-title">Activity</h3>
            <div class="activity-rows">
              <div class="activity-row">
                <span class="activity-label">Last active</span>
                <span class="activity-value">{{ formatDate(profile.lastActivity) }}</span>
              </div>
              <div class="activity-row">
                <span class="activity-label">Active sessions</span>
                <span class="activity-value">{{ profile.activeSessions }}</span>
              </div>
            </div>
          </section>

          <!-- Change Password -->
          <section class="card">
            <h3 class="section-title">Change Password</h3>
            <form class="pw-form" @submit.prevent="changePassword">
              <input
                v-model="currentPassword"
                type="password"
                placeholder="Current password"
                class="field"
                :disabled="pwLoading"
              />
              <input
                v-model="newPassword"
                type="password"
                placeholder="New password (min 6 characters)"
                class="field"
                :disabled="pwLoading"
              />
              <input
                v-model="confirmPassword"
                type="password"
                placeholder="Confirm new password"
                class="field"
                :disabled="pwLoading"
              />
              <div v-if="pwError" class="feedback error">{{ pwError }}</div>
              <div v-if="pwSuccess" class="feedback success">Password changed successfully.</div>
              <button type="submit" class="btn primary" :disabled="pwLoading">
                {{ pwLoading ? 'Saving…' : 'Change Password' }}
              </button>
            </form>
          </section>

          <!-- Delete Account -->
          <section class="card danger-card">
            <h3 class="section-title danger-title">Danger Zone</h3>
            <p class="danger-desc">
              Permanently deletes your account, your rooms, all messages and files in those rooms.
              This action cannot be undone.
            </p>

            <div v-if="!showDeleteConfirm">
              <button class="btn danger" @click="showDeleteConfirm = true">Delete My Account</button>
            </div>

            <div v-else class="delete-confirm">
              <p class="confirm-text">Enter your password to confirm deletion:</p>
              <input
                v-model="deletePassword"
                type="password"
                placeholder="Your password"
                class="field"
                :disabled="deleteLoading"
              />
              <div v-if="deleteError" class="feedback error">{{ deleteError }}</div>
              <div class="confirm-actions">
                <button class="btn danger" :disabled="deleteLoading" @click="deleteAccount">
                  {{ deleteLoading ? 'Deleting…' : 'Yes, delete my account' }}
                </button>
                <button class="btn secondary" :disabled="deleteLoading" @click="showDeleteConfirm = false; deletePassword = ''; deleteError = null">
                  Cancel
                </button>
              </div>
            </div>
          </section>
        </template>
      </div>
    </div>
  </div>
</template>

<style scoped>
.profile-overlay {
  position: fixed; inset: 0;
  background: rgba(0,0,0,0.65);
  display: flex; align-items: center; justify-content: center;
  z-index: 1000;
}

.profile-modal {
  background: #1e1e2e;
  border: 1px solid #45475a;
  border-radius: 14px;
  width: min(540px, 96vw);
  max-height: 88vh;
  display: flex; flex-direction: column;
  overflow: hidden;
}

.modal-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #313244;
  flex-shrink: 0;
}
.modal-header h2 { margin: 0; font-size: 1.1rem; color: #cdd6f4; }
.close-btn { background: none; border: none; color: #6c7086; font-size: 1.1rem; cursor: pointer; }
.close-btn:hover { color: #cdd6f4; }

.modal-body {
  overflow-y: auto;
  padding: 16px 20px;
  display: flex; flex-direction: column; gap: 14px;
}

.state-msg { color: #6c7086; font-size: 0.9rem; padding: 8px 0; }
.state-msg.error { color: #f38ba8; }

.card {
  background: #181825;
  border: 1px solid #313244;
  border-radius: 10px;
  padding: 16px;
}

.section-title {
  margin: 0 0 12px;
  font-size: 0.78rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.06em;
  color: #6c7086;
}

/* User info */
.avatar-row { display: flex; align-items: center; gap: 14px; }
.avatar {
  width: 52px; height: 52px; border-radius: 50%;
  background: #313244; color: #89b4fa;
  display: flex; align-items: center; justify-content: center;
  font-size: 1.4rem; font-weight: 700; flex-shrink: 0;
}
.user-info { display: flex; flex-direction: column; gap: 3px; }
.username { font-size: 1.05rem; font-weight: 700; color: #cdd6f4; }
.email { font-size: 0.85rem; color: #a6adc8; }
.since { font-size: 0.78rem; color: #6c7086; margin-top: 2px; }

/* Stats */
.stats-grid { display: flex; gap: 0; }
.stat {
  flex: 1; text-align: center; padding: 8px 4px;
  border-right: 1px solid #313244;
}
.stat:last-child { border-right: none; }
.stat-value { font-size: 1.4rem; font-weight: 700; color: #89b4fa; }
.stat-label { font-size: 0.75rem; color: #6c7086; margin-top: 2px; }

/* Activity */
.activity-rows { display: flex; flex-direction: column; gap: 8px; }
.activity-row { display: flex; justify-content: space-between; font-size: 0.88rem; }
.activity-label { color: #6c7086; }
.activity-value { color: #cdd6f4; font-weight: 500; }

/* Password form */
.pw-form { display: flex; flex-direction: column; gap: 10px; }
.field {
  background: #313244; border: 1px solid #45475a;
  border-radius: 7px; color: #cdd6f4;
  font-size: 0.88rem; padding: 8px 12px; outline: none;
  width: 100%; box-sizing: border-box;
}
.field:focus { border-color: #89b4fa; }
.field::placeholder { color: #6c7086; }
.field:disabled { opacity: 0.5; }

.feedback { font-size: 0.82rem; padding: 2px 0; }
.feedback.error { color: #f38ba8; }
.feedback.success { color: #a6e3a1; }

.btn {
  border: none; border-radius: 7px; font-size: 0.88rem; font-weight: 600;
  padding: 8px 16px; cursor: pointer; transition: background 0.15s;
  width: fit-content;
}
.btn:disabled { opacity: 0.5; cursor: not-allowed; }
.btn.primary { background: #89b4fa; color: #1e1e2e; }
.btn.primary:hover:not(:disabled) { background: #74c7ec; }
.btn.secondary { background: #313244; color: #cdd6f4; border: 1px solid #45475a; }
.btn.secondary:hover:not(:disabled) { background: #45475a; }
.btn.danger { background: rgba(243,139,168,0.15); color: #f38ba8; border: 1px solid rgba(243,139,168,0.4); }
.btn.danger:hover:not(:disabled) { background: rgba(243,139,168,0.25); }

/* Danger zone */
.danger-card { border-color: rgba(243,139,168,0.25); }
.danger-title { color: #f38ba8; }
.danger-desc { font-size: 0.83rem; color: #a6adc8; margin: 0 0 14px; line-height: 1.5; }

.delete-confirm { display: flex; flex-direction: column; gap: 10px; }
.confirm-text { font-size: 0.85rem; color: #a6adc8; margin: 0; }
.confirm-actions { display: flex; gap: 8px; }
</style>
