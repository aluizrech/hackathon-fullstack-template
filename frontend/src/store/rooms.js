import { reactive } from 'vue'
import { roomsApi } from '../services/roomsApi'
import { authStore } from './auth'

function normalizeRoom(dto) {
  return {
    ...dto,
    type: dto.visibility === 'PUBLIC' ? 'public' : 'private',
    unreadCount: 0,
    lastMessage: null,
  }
}

function normalizeMember(dto) {
  return {
    id: dto.userId,
    userId: dto.userId,
    username: dto.username,
    status: (dto.presenceStatus || 'OFFLINE').toLowerCase(),
    role: dto.role,
  }
}

export const roomsStore = reactive({
  myRooms: [],
  pendingInvitations: [],
  selectedRoomId: null,
  selectedRoom: null,
  selectedMembers: [],
  selectedBanned: [],
  selfBannedRoomId: null,

  get myPublicRooms() { return this.myRooms.filter(r => r.type === 'public') },
  get myPrivateRooms() { return this.myRooms.filter(r => r.type === 'private') },

  async loadMyRooms() {
    try {
      const rooms = await roomsApi.getMyRooms()
      this.myRooms = (rooms ?? []).map(normalizeRoom)
    } catch { this.myRooms = [] }
  },

  async selectRoom(roomId) {
    this.selectedRoomId = roomId
    await Promise.all([
      this.loadRoomDetails(roomId),
      this.loadMembers(roomId),
    ])
  },

  async loadRoomDetails(roomId) {
    try {
      const room = await roomsApi.getRoom(roomId)
      this.selectedRoom = normalizeRoom(room)
      const idx = this.myRooms.findIndex(r => r.id === roomId)
      if (idx >= 0) Object.assign(this.myRooms[idx], this.selectedRoom)
    } catch {
      this.selectedRoom = this.myRooms.find(r => r.id === roomId) ?? null
    }
  },

  async loadMembers(roomId) {
    try {
      const members = await roomsApi.getMembers(roomId)
      this.selectedMembers = (members ?? []).map(normalizeMember)
    } catch { this.selectedMembers = [] }
  },

  async loadBanned(roomId) {
    try {
      const banned = await roomsApi.getBanned(roomId)
      this.selectedBanned = banned ?? []
    } catch { this.selectedBanned = [] }
  },

  async createRoom(name, description, visibility) {
    const room = await roomsApi.createRoom(name, description, visibility)
    const normalized = normalizeRoom(room)
    this.myRooms.push(normalized)
    return normalized
  },

  async joinRoom(roomId) {
    await roomsApi.joinRoom(roomId)
    await this.loadMyRooms()
  },

  async leaveRoom(roomId) {
    await roomsApi.leaveRoom(roomId)
    this.myRooms = this.myRooms.filter(r => r.id !== roomId)
    if (this.selectedRoomId === roomId) {
      this.selectedRoomId = null
      this.selectedRoom = null
      this.selectedMembers = []
    }
  },

  async deleteRoom(roomId) {
    await roomsApi.deleteRoom(roomId)
    this.myRooms = this.myRooms.filter(r => r.id !== roomId)
    if (this.selectedRoomId === roomId) {
      this.selectedRoomId = null
      this.selectedRoom = null
      this.selectedMembers = []
    }
  },

  async updateRoom(roomId, data) {
    await roomsApi.updateRoom(roomId, data)
    await this.loadRoomDetails(roomId)
  },

  async inviteUser(roomId, username) {
    return roomsApi.inviteUser(roomId, username)
  },

  async acceptInvitation(roomId) {
    await roomsApi.acceptInvitation(roomId)
    this.pendingInvitations = this.pendingInvitations.filter(i => i.roomId !== roomId)
    await this.loadMyRooms()
  },

  async declineInvitation(roomId) {
    await roomsApi.declineInvitation(roomId)
    this.pendingInvitations = this.pendingInvitations.filter(i => i.roomId !== roomId)
  },

  async removeMember(roomId, userId) {
    await roomsApi.removeMember(roomId, userId)
    this.selectedMembers = this.selectedMembers.filter(m => m.userId !== userId)
    await this.loadBanned(roomId)
  },

  async unbanUser(roomId, userId) {
    await roomsApi.unbanUser(roomId, userId)
    this.selectedBanned = this.selectedBanned.filter(b => b.userId !== userId)
  },

  async grantAdmin(roomId, userId) {
    await roomsApi.grantAdmin(roomId, userId)
    const m = this.selectedMembers.find(m => m.userId === userId)
    if (m && m.role !== 'owner') m.role = 'admin'
  },

  async revokeAdmin(roomId, userId) {
    await roomsApi.revokeAdmin(roomId, userId)
    const m = this.selectedMembers.find(m => m.userId === userId)
    if (m && m.role === 'admin') m.role = 'member'
  },

  async loadPendingInvitations() {
    try {
      this.pendingInvitations = await roomsApi.getPendingInvitations() ?? []
    } catch { this.pendingInvitations = [] }
  },

  handleRoomEvent(type, data) {
    const roomId = data.roomId
    if (type === 'MEMBER_JOINED') {
      if (this.selectedRoomId === roomId) this.loadMembers(roomId)
    }
    if (type === 'MEMBER_LEFT' || type === 'MEMBER_BANNED') {
      if (this.selectedRoomId === roomId)
        this.selectedMembers = this.selectedMembers.filter(m => m.userId !== data.userId)
      // Current user was banned — evict them from the room immediately
      if (type === 'MEMBER_BANNED' && data.userId === authStore.user?.id) {
        this.myRooms = this.myRooms.filter(r => r.id !== roomId)
        if (this.selectedRoomId === roomId) {
          this.selectedRoomId = null
          this.selectedRoom = null
          this.selectedMembers = []
        }
        this.selfBannedRoomId = roomId
      }
    }
    if (type === 'MEMBER_UNBANNED') {
      if (this.selectedRoomId === roomId) this.loadBanned(roomId)
    }
    if (type === 'ADMIN_GRANTED') {
      const m = this.selectedMembers.find(m => m.userId === data.userId)
      if (m) m.role = 'admin'
    }
    if (type === 'ADMIN_REVOKED') {
      const m = this.selectedMembers.find(m => m.userId === data.userId)
      if (m) m.role = 'member'
    }
    if (type === 'ROOM_INVITATION') {
      if (!this.pendingInvitations.some(inv => inv.id === data.id)) {
        this.pendingInvitations.push(data)
      }
    }
  },
})
