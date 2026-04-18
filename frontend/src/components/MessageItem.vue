<script setup>
import { ref, computed } from 'vue'
import { chatStore } from '../store/chat'
import { authStore } from '../store/auth'
import { attachmentsApi } from '../services/attachmentsApi'

const props = defineProps({
  message: { type: Object, required: true },
  canDelete: { type: Boolean, default: false },
})

const showMenu = ref(false)

const isOwn = computed(() => props.message.senderId === authStore.user?.id)

const formattedTime = computed(() => {
  const d = new Date(props.message.createdAt)
  return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
})

function onReply() {
  chatStore.setReplyTo(props.message)
  showMenu.value = false
}

function onEdit() {
  chatStore.setEditingMessage(props.message)
  showMenu.value = false
}

function onDelete() {
  chatStore.deleteMessage(props.message.id)
  showMenu.value = false
}

function formatFileSize(bytes) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

function isImage(att) {
  return att.contentType?.startsWith('image/')
}

function imageUrl(att) {
  return attachmentsApi.downloadUrl(att.id)
}

function downloadFile(att) {
  attachmentsApi.downloadFile(att.id, att.originalFileName)
}
</script>

<template>
  <div
    class="message-item"
    :class="{ own: isOwn, pending: message.pending }"
    @mouseenter="showMenu = true"
    @mouseleave="showMenu = false"
  >
    <div class="avatar">{{ (message.senderUsername || '?')[0].toUpperCase() }}</div>

    <div class="content">
      <div class="meta">
        <span class="author">{{ message.senderUsername }}</span>
        <span class="time">{{ formattedTime }}</span>
        <span v-if="message.edited" class="edited">edited</span>
        <span v-if="message.pending" class="edited">sending…</span>
      </div>

      <div v-if="message.replyToPreview" class="reply-preview">
        <span class="reply-author">{{ message.replyToPreview.senderUsername }}</span>
        <span class="reply-text">{{ message.replyToPreview.content }}</span>
      </div>

      <div class="text">{{ message.content }}</div>

      <div v-if="message.attachments?.length" class="attachments">
        <template v-for="att in message.attachments" :key="att.id">
          <div v-if="isImage(att)" class="attachment attachment-image">
            <img :src="imageUrl(att)" :alt="att.originalFileName" class="att-img" @click="downloadFile(att)" />
            <div class="att-caption">
              <span class="att-name">{{ att.originalFileName }}</span>
              <span class="att-size">{{ formatFileSize(att.size) }}</span>
            </div>
          </div>
          <div v-else class="attachment">
            <span class="att-icon">📎</span>
            <span class="att-name">{{ att.originalFileName }}</span>
            <span class="att-size">{{ formatFileSize(att.size) }}</span>
            <button class="att-download" @click="downloadFile(att)" title="Download">↓</button>
          </div>
        </template>
      </div>
    </div>

    <div v-show="showMenu && !message.pending" class="msg-menu">
      <button @click="onReply" title="Reply">↩</button>
      <button v-if="isOwn" @click="onEdit" title="Edit">✏️</button>
      <button v-if="isOwn || canDelete" @click="onDelete" title="Delete">🗑</button>
    </div>
  </div>
</template>

<style scoped>
.message-item {
  display: flex;
  gap: 10px;
  padding: 4px 12px;
  border-radius: 6px;
  position: relative;
  transition: background 0.1s;
}
.message-item:hover { background: rgba(255,255,255,0.03); }
.message-item.pending { opacity: 0.55; }

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #45475a;
  color: #cdd6f4;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.8rem;
  font-weight: 700;
  flex-shrink: 0;
  margin-top: 2px;
}

.content { flex: 1; min-width: 0; }

.meta {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-bottom: 2px;
}
.author { font-weight: 700; font-size: 0.9rem; color: #89b4fa; }
.time { font-size: 0.75rem; color: #6c7086; }
.edited { font-size: 0.72rem; color: #6c7086; font-style: italic; }

.reply-preview {
  display: flex;
  gap: 6px;
  padding: 4px 8px;
  background: #313244;
  border-left: 3px solid #89b4fa;
  border-radius: 4px;
  margin-bottom: 4px;
  font-size: 0.82rem;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.reply-author { color: #89b4fa; font-weight: 600; flex-shrink: 0; }
.reply-text { color: #a6adc8; overflow: hidden; text-overflow: ellipsis; }

.text {
  color: #cdd6f4;
  font-size: 0.92rem;
  line-height: 1.5;
  white-space: pre-wrap;
  word-break: break-word;
}

.attachments { display: flex; flex-direction: column; gap: 4px; margin-top: 6px; }
.attachment {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  background: #313244;
  border-radius: 6px;
  border: 1px solid #45475a;
  font-size: 0.85rem;
}
.att-icon { font-size: 1rem; }
.att-name { color: #cdd6f4; font-weight: 500; }
.att-size { color: #6c7086; }
.att-download { color: #89b4fa; background: none; border: none; cursor: pointer; margin-left: auto; font-weight: 700; font-size: 1rem; }
.att-download:hover { color: #74c7ec; }

.attachment-image { flex-direction: column; align-items: flex-start; padding: 6px; }
.att-img { max-width: 320px; max-height: 240px; border-radius: 6px; cursor: pointer; display: block; }
.att-img:hover { opacity: 0.9; }
.att-caption { display: flex; gap: 8px; margin-top: 4px; }

.msg-menu {
  position: absolute;
  right: 12px;
  top: 4px;
  display: flex;
  gap: 2px;
  background: #313244;
  border: 1px solid #45475a;
  border-radius: 6px;
  padding: 2px;
  z-index: 10;
}
.msg-menu button {
  background: none;
  border: none;
  cursor: pointer;
  padding: 3px 6px;
  border-radius: 4px;
  font-size: 0.9rem;
  color: #cdd6f4;
  transition: background 0.1s;
}
.msg-menu button:hover { background: #45475a; }
</style>
