<script setup>
import { ref, watch, nextTick, onMounted, onUnmounted, computed } from 'vue'
import { chatStore } from '../store/chat'
import MessageItem from './MessageItem.vue'

const listEl = ref(null)
const sentinelEl = ref(null)
const isAtBottom = ref(true)
const loadingMore = ref(false)

const isRoomAdmin = computed(() => chatStore.currentRoom?.admin ?? false)

function checkBottom() {
  const el = listEl.value
  if (!el) return
  isAtBottom.value = el.scrollHeight - el.scrollTop - el.clientHeight < 80
}

async function scrollToBottom(force = false) {
  await nextTick()
  if (listEl.value && (isAtBottom.value || force)) {
    listEl.value.scrollTop = listEl.value.scrollHeight
  }
}

let observer = null
onMounted(() => {
  scrollToBottom(true)
  listEl.value?.addEventListener('scroll', checkBottom)

  observer = new IntersectionObserver(async (entries) => {
    if (entries[0].isIntersecting && !loadingMore.value && chatStore.currentChat) {
      loadingMore.value = true
      const el = listEl.value
      const prevHeight = el?.scrollHeight ?? 0
      await chatStore.loadMoreMessages()
      await nextTick()
      if (el) el.scrollTop = el.scrollHeight - prevHeight
      loadingMore.value = false
    }
  }, { threshold: 0.1 })

  if (sentinelEl.value) observer.observe(sentinelEl.value)
})

onUnmounted(() => {
  listEl.value?.removeEventListener('scroll', checkBottom)
  observer?.disconnect()
})

watch(() => chatStore.currentMessages.length, () => scrollToBottom())
watch(() => chatStore.currentChat?.id, () => scrollToBottom(true))
</script>

<template>
  <div class="message-list" ref="listEl">
    <div ref="sentinelEl" class="sentinel">
      <span v-if="loadingMore" class="loading-indicator">Loading older messages…</span>
    </div>

    <div v-if="!chatStore.currentChat" class="empty-state">
      <div class="empty-icon">💬</div>
      <p>Select a room or contact to start chatting</p>
    </div>

    <template v-else>
      <MessageItem
        v-for="msg in chatStore.currentMessages"
        :key="msg.id ?? msg.clientId"
        :message="msg"
        :canDelete="isRoomAdmin"
      />
    </template>

    <div v-if="!isAtBottom && chatStore.currentChat" class="scroll-to-bottom" @click="scrollToBottom(true)">
      ↓ New messages
    </div>
  </div>
</template>

<style scoped>
.message-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 12px 0;
  position: relative;
}

.sentinel {
  min-height: 1px;
  display: flex;
  justify-content: center;
  padding: 4px;
}

.loading-indicator {
  font-size: 0.8rem;
  color: #6c7086;
  padding: 6px 14px;
  background: #313244;
  border-radius: 20px;
}

.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #6c7086;
  gap: 12px;
}
.empty-icon { font-size: 3rem; }

.scroll-to-bottom {
  position: sticky;
  bottom: 12px;
  align-self: center;
  background: #89b4fa;
  color: #1e1e2e;
  font-size: 0.82rem;
  font-weight: 700;
  padding: 5px 14px;
  border-radius: 20px;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0,0,0,0.3);
  z-index: 5;
}
</style>
