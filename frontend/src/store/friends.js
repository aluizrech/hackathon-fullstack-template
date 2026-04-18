import { reactive } from 'vue'
import { friendsApi } from '../services/friendsApi'
import { authStore } from './auth'
import { presenceStore } from './presence'

export const friendsStore = reactive({
  friends: [],        // FriendDto[]
  requests: [],       // FriendRequestDto[] (pending, incoming + outgoing)
  bans: [],           // UserBanDto[]
  loading: false,

  get incoming() {
    const me = authStore.user?.username
    return this.requests.filter(r => r.status === 'PENDING' && r.receiverUsername === me)
  },

  get outgoing() {
    const me = authStore.user?.username
    return this.requests.filter(r => r.status === 'PENDING' && r.senderUsername === me)
  },

  get incomingCount() {
    return this.incoming.length
  },

  isFriend(userId) {
    return this.friends.some(f => f.userId === userId)
  },

  isBanned(userId) {
    return this.bans.some(b => b.bannedUserId === userId)
  },

  async load() {
    try {
      const [friends, requests, bans] = await Promise.all([
        friendsApi.listFriends(),
        friendsApi.listRequests(),
        friendsApi.listBans(),
      ])
      this.friends = friends ?? []
      this.requests = requests ?? []
      this.bans = bans ?? []
      // Seed presence store with initial statuses from the API response
      this.friends.forEach(f => {
        if (f.userId && f.presenceStatus) presenceStore.update(f.userId, f.presenceStatus)
      })
    } catch {
      // Backend not available yet — use empty lists
    }
  },

  async sendRequest(username, message) {
    const r = await friendsApi.sendRequest(username, message)
    this.requests.push(r)
    return r
  },

  async acceptRequest(id) {
    const r = await friendsApi.acceptRequest(id)
    this.requests = this.requests.filter(req => req.id !== id)
    await this.load()
    return r
  },

  async rejectRequest(id) {
    await friendsApi.rejectRequest(id)
    this.requests = this.requests.filter(req => req.id !== id)
  },

  async cancelRequest(id) {
    await friendsApi.cancelRequest(id)
    this.requests = this.requests.filter(req => req.id !== id)
  },

  async removeFriend(friendshipId) {
    await friendsApi.removeFriend(friendshipId)
    this.friends = this.friends.filter(f => f.friendshipId !== friendshipId)
  },

  async banUser(userId) {
    const b = await friendsApi.banUser(userId)
    this.bans.push(b)
    this.friends = this.friends.filter(f => f.userId !== userId)
    return b
  },

  async unbanUser(userId) {
    await friendsApi.unbanUser(userId)
    this.bans = this.bans.filter(b => b.bannedUserId !== userId)
  },

  // Called from WebSocket notifications
  handleNotification(type, data) {
    if (type === 'FRIEND_REQUEST') {
      if (!this.requests.some(r => r.id === data.id)) this.requests.push(data)
    }
    if (type === 'FRIEND_ACCEPTED') {
      this.requests = this.requests.filter(r => r.id !== data.id)
      this.load()
    }
    if (type === 'FRIEND_REJECTED') {
      this.requests = this.requests.filter(r => r.id !== data.requestId)
    }
    if (type === 'FRIEND_REQUEST_CANCELLED') {
      this.requests = this.requests.filter(r => r.id !== data.requestId)
    }
    if (type === 'USER_BANNED') {
      this.friends = this.friends.filter(f => f.userId !== data.byUserId)
    }
  },
})
