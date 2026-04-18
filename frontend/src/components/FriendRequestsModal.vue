<script setup>
import { ref } from 'vue'
import { friendsStore } from '../store/friends'

defineEmits(['close'])

const tab = ref('incoming')
const loading = ref({})

async function accept(id) {
  loading.value[id] = true
  try { await friendsStore.acceptRequest(id) } finally { delete loading.value[id] }
}

async function reject(id) {
  loading.value[id] = true
  try { await friendsStore.rejectRequest(id) } finally { delete loading.value[id] }
}

async function cancel(id) {
  loading.value[id] = true
  try { await friendsStore.cancelRequest(id) } finally { delete loading.value[id] }
}

function formatDate(d) {
  return new Date(d).toLocaleDateString()
}
</script>

<template>
  <div class="modal-overlay" @click.self="$emit('close')">
    <div class="modal">
      <div class="modal-header">
        <h2>Friend Requests</h2>
        <button class="close-btn" @click="$emit('close')">✕</button>
      </div>

      <div class="tabs">
        <button :class="['tab', { active: tab === 'incoming' }]" @click="tab = 'incoming'">
          Incoming
          <span v-if="friendsStore.incoming.length" class="tab-badge">{{ friendsStore.incoming.length }}</span>
        </button>
        <button :class="['tab', { active: tab === 'outgoing' }]" @click="tab = 'outgoing'">
          Outgoing
          <span v-if="friendsStore.outgoing.length" class="tab-badge outgoing-badge">{{ friendsStore.outgoing.length }}</span>
        </button>
      </div>

      <div class="modal-body">
        <!-- Incoming: accept / reject only -->
        <template v-if="tab === 'incoming'">
          <div v-if="!friendsStore.incoming.length" class="empty">No incoming requests.</div>
          <div v-for="r in friendsStore.incoming" :key="r.id" class="request-item">
            <div class="request-info">
              <span class="username">{{ r.senderUsername }}</span>
              <span class="date">{{ formatDate(r.createdAt) }}</span>
              <span v-if="r.message" class="msg-preview">"{{ r.message }}"</span>
            </div>
            <div class="request-actions">
              <button class="accept-btn" :disabled="loading[r.id]" @click="accept(r.id)">Accept</button>
              <button class="reject-btn" :disabled="loading[r.id]" @click="reject(r.id)">Reject</button>
            </div>
          </div>
        </template>

        <!-- Outgoing: cancel only -->
        <template v-if="tab === 'outgoing'">
          <div v-if="!friendsStore.outgoing.length" class="empty">No outgoing requests.</div>
          <div v-for="r in friendsStore.outgoing" :key="r.id" class="request-item">
            <div class="request-info">
              <span class="username">→ {{ r.receiverUsername }}</span>
              <span class="date">{{ formatDate(r.createdAt) }}</span>
              <span v-if="r.message" class="msg-preview">"{{ r.message }}"</span>
            </div>
            <div class="request-actions">
              <span class="status-badge pending">Pending</span>
              <button class="cancel-btn" :disabled="loading[r.id]" @click="cancel(r.id)">Cancel</button>
            </div>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<style scoped>
.modal-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.6);
  display: flex; align-items: center; justify-content: center; z-index: 1000;
}
.modal {
  background: #1e1e2e; border: 1px solid #45475a; border-radius: 12px;
  width: min(480px, 95vw); max-height: 70vh; display: flex; flex-direction: column; overflow: hidden;
}
.modal-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 20px; border-bottom: 1px solid #313244;
}
.modal-header h2 { margin: 0; font-size: 1.05rem; color: #cdd6f4; }
.close-btn { background: none; border: none; color: #6c7086; font-size: 1.1rem; cursor: pointer; }
.tabs {
  display: flex; gap: 2px; padding: 10px 16px 0; border-bottom: 1px solid #313244;
}
.tab {
  background: none; border: none; color: #6c7086; padding: 6px 14px;
  cursor: pointer; font-size: 0.88rem; border-bottom: 2px solid transparent;
  margin-bottom: -1px; display: flex; align-items: center; gap: 6px;
}
.tab.active { color: #89b4fa; border-bottom-color: #89b4fa; }
.tab-badge {
  background: #f38ba8; color: #1e1e2e; font-size: 0.68rem; font-weight: 700;
  padding: 1px 5px; border-radius: 8px;
}
.modal-body { padding: 16px 20px; overflow-y: auto; display: flex; flex-direction: column; gap: 8px; }
.empty { color: #6c7086; font-size: 0.88rem; text-align: center; padding: 20px; }
.request-item {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  padding: 10px; background: #313244; border-radius: 8px;
}
.request-info { display: flex; flex-direction: column; gap: 2px; flex: 1; min-width: 0; }
.username { font-weight: 700; color: #cdd6f4; font-size: 0.9rem; }
.date { font-size: 0.75rem; color: #6c7086; }
.msg-preview { font-size: 0.8rem; color: #a6adc8; font-style: italic; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.request-actions { display: flex; gap: 6px; flex-shrink: 0; }
.accept-btn {
  background: #a6e3a1; color: #1e1e2e; border: none;
  padding: 4px 12px; border-radius: 6px; font-weight: 700; font-size: 0.82rem; cursor: pointer;
}
.accept-btn:hover:not(:disabled) { background: #8fd69a; }
.accept-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.reject-btn {
  background: none; border: 1px solid #f38ba8; color: #f38ba8;
  padding: 4px 12px; border-radius: 6px; font-size: 0.82rem; cursor: pointer;
}
.reject-btn:hover:not(:disabled) { background: rgba(243,139,168,0.1); }
.reject-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.status-badge.pending {
  font-size: 0.72rem; color: #f9e2af; background: rgba(249,226,175,0.12);
  padding: 2px 8px; border-radius: 5px; font-weight: 600; flex-shrink: 0;
}
.outgoing-badge {
  background: #f9e2af; color: #1e1e2e;
}
.cancel-btn {
  background: none; border: 1px solid #6c7086; color: #a6adc8;
  padding: 4px 12px; border-radius: 6px; font-size: 0.82rem; cursor: pointer;
  transition: all 0.15s;
}
.cancel-btn:hover:not(:disabled) { border-color: #f38ba8; color: #f38ba8; }
.cancel-btn:disabled { opacity: 0.5; cursor: not-allowed; }
</style>
