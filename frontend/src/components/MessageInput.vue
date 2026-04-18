<script setup>
import { ref, watch, nextTick, computed } from 'vue'
import { chatStore } from '../store/chat'
import { friendsStore } from '../store/friends'
import EmojiPicker from './EmojiPicker.vue'

// DM is blocked if the backend returned 403 when opening the chat (getOrCreateDmChat).
// We reflect this by checking if the current DM has no backendChatId despite being selected.
const dmBlocked = computed(() => {
  if (chatStore.currentChat?.type !== 'dm') return false
  return !chatStore.currentChat?.backendChatId
})

const inputEl = ref(null)
const text = ref('')
const showEmoji = ref(false)
const fileInputEl = ref(null)
const pendingFiles = ref([])

watch(() => chatStore.editingMessage, async (msg) => {
  if (msg) {
    text.value = msg.text
    await nextTick()
    inputEl.value?.focus()
  }
})

function send() {
  const trimmed = text.value.trim()
  if (!trimmed && pendingFiles.value.length === 0) return

  if (chatStore.editingMessage) {
    chatStore.editMessage(chatStore.editingMessage.id, trimmed)
  } else {
    chatStore.sendMessage(trimmed, [...pendingFiles.value])
  }

  text.value = ''
  pendingFiles.value = []
  showEmoji.value = false
}

function onKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    send()
  }
  if (e.key === 'Escape') {
    chatStore.clearReply()
    chatStore.clearEditing()
    text.value = ''
  }
}

function insertEmoji(emoji) {
  text.value += emoji
  showEmoji.value = false
  nextTick(() => inputEl.value?.focus())
}

function onFileChange(e) {
  const files = Array.from(e.target.files)
  pendingFiles.value = [...pendingFiles.value, ...files]
  e.target.value = ''
}

function removeFile(index) {
  pendingFiles.value.splice(index, 1)
}

function onPaste(e) {
  const items = e.clipboardData?.items
  if (!items) return
  for (const item of items) {
    if (item.kind === 'file') {
      e.preventDefault()
      const file = item.getAsFile()
      if (file) pendingFiles.value.push(file)
    }
  }
}

function cancelEdit() {
  chatStore.clearEditing()
  text.value = ''
}
</script>

<template>
  <div class="input-area">
    <div v-if="dmBlocked" class="blocked-notice">
      🚫 You cannot message this person (not friends or banned)
    </div>
    <template v-else>
    <div v-if="chatStore.editingMessage" class="context-bar editing">
      <span>✏️ Editing message</span>
      <button @click="cancelEdit">✕</button>
    </div>

    <div v-else-if="chatStore.replyTo" class="context-bar reply">
      <span>↩ Replying to <strong>{{ chatStore.replyTo.senderUsername }}</strong>: {{ (chatStore.replyTo.content || '').slice(0, 50) }}</span>
      <button @click="chatStore.clearReply">✕</button>
    </div>

    <div v-if="pendingFiles.length" class="pending-files">
      <div v-for="(f, i) in pendingFiles" :key="i" class="pending-file">
        <span class="file-icon">{{ f.type.startsWith('image/') ? '🖼' : '📎' }}</span>
        <span class="file-name">{{ f.name }}</span>
        <button @click="removeFile(i)">✕</button>
      </div>
    </div>

    <div class="input-row">
      <button class="tool-btn" @click="showEmoji = !showEmoji" title="Emoji">😊</button>
      <button class="tool-btn" @click="fileInputEl.click()" title="Attach file">📎</button>
      <input ref="fileInputEl" type="file" multiple hidden @change="onFileChange" />

      <textarea
        ref="inputEl"
        v-model="text"
        :placeholder="chatStore.editingMessage ? 'Edit message…' : 'Type a message… (Shift+Enter for new line)'"
        @keydown="onKeydown"
        @paste="onPaste"
        rows="1"
        class="text-input"
      />

      <button class="send-btn" @click="send" :disabled="!text.trim() && pendingFiles.length === 0">
        {{ chatStore.editingMessage ? 'Save' : 'Send' }}
      </button>
    </div>

    <div v-if="showEmoji" class="emoji-popover" @click.stop>
      <EmojiPicker @pick="insertEmoji" />
    </div>
    </template>
  </div>
</template>

<style scoped>
.input-area {
  background: #1e1e2e;
  border-top: 1px solid #313244;
  padding: 8px 12px;
  position: relative;
  flex-shrink: 0;
}
.blocked-notice {
  padding: 12px;
  color: #f38ba8;
  font-size: 0.88rem;
  text-align: center;
}

.context-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 10px;
  border-radius: 6px;
  font-size: 0.82rem;
  margin-bottom: 6px;
}
.context-bar.reply { background: rgba(137,180,250,0.12); border-left: 3px solid #89b4fa; color: #a6adc8; }
.context-bar.editing { background: rgba(249,226,175,0.1); border-left: 3px solid #f9e2af; color: #f9e2af; }
.context-bar button { background: none; border: none; color: inherit; cursor: pointer; font-size: 0.9rem; opacity: 0.7; }
.context-bar button:hover { opacity: 1; }
.context-bar strong { color: #89b4fa; }

.pending-files {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 6px;
}
.pending-file {
  display: flex;
  align-items: center;
  gap: 5px;
  background: #313244;
  border-radius: 6px;
  padding: 3px 8px;
  font-size: 0.82rem;
  color: #cdd6f4;
}
.file-icon { font-size: 0.9rem; }
.file-name { max-width: 120px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.pending-file button { background: none; border: none; color: #6c7086; cursor: pointer; font-size: 0.8rem; }
.pending-file button:hover { color: #f38ba8; }

.input-row {
  display: flex;
  align-items: flex-end;
  gap: 6px;
}

.tool-btn {
  background: none;
  border: none;
  font-size: 1.2rem;
  cursor: pointer;
  padding: 6px;
  border-radius: 6px;
  transition: background 0.1s;
  flex-shrink: 0;
  line-height: 1;
}
.tool-btn:hover { background: #313244; }

.text-input {
  flex: 1;
  background: #313244;
  border: 1px solid #45475a;
  border-radius: 8px;
  color: #cdd6f4;
  font-size: 0.92rem;
  padding: 8px 12px;
  resize: none;
  outline: none;
  font-family: inherit;
  line-height: 1.5;
  max-height: 120px;
  overflow-y: auto;
  transition: border-color 0.15s;
}
.text-input:focus { border-color: #89b4fa; }
.text-input::placeholder { color: #6c7086; }

.send-btn {
  background: #89b4fa;
  color: #1e1e2e;
  border: none;
  border-radius: 8px;
  padding: 8px 18px;
  font-weight: 700;
  font-size: 0.9rem;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.15s;
}
.send-btn:hover:not(:disabled) { background: #74c7ec; }
.send-btn:disabled { opacity: 0.45; cursor: not-allowed; }

.emoji-popover {
  position: absolute;
  bottom: 100%;
  left: 12px;
  z-index: 100;
  margin-bottom: 4px;
}
</style>
