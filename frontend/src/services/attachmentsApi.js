import { API_BASE_URL } from '../config/api'
import { authStore } from '../store/auth'

function authHeaders() {
  return authStore.token ? { Authorization: `Bearer ${authStore.token}` } : {}
}

export const attachmentsApi = {
  async upload(chatId, file, comment = '') {
    const form = new FormData()
    form.append('chatId', chatId)
    form.append('file', file)
    if (comment) form.append('comment', comment)

    const res = await fetch(`${API_BASE_URL}/api/attachments/upload`, {
      method: 'POST',
      headers: authHeaders(),
      body: form,
    })
    if (!res.ok) {
      const err = await res.json().catch(() => ({}))
      throw new Error(err.message || 'Upload failed')
    }
    return res.json()
  },

  downloadUrl(attachmentId) {
    const token = authStore.token
    return `${API_BASE_URL}/api/attachments/${attachmentId}${token ? `?token=${encodeURIComponent(token)}` : ''}`
  },

  async downloadFile(attachmentId, originalFileName) {
    const res = await fetch(`${API_BASE_URL}/api/attachments/${attachmentId}`, {
      headers: authHeaders(),
    })
    if (!res.ok) throw new Error('Download failed')
    const blob = await res.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = originalFileName
    a.click()
    URL.revokeObjectURL(url)
  },
}
