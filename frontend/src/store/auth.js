import { reactive } from 'vue'

const TOKEN_KEY = 'auth_token'
const USER_KEY = 'auth_user'

function getFromStorage(key) {
  return localStorage.getItem(key) || sessionStorage.getItem(key) || null
}

export const authStore = reactive({
  token: getFromStorage(TOKEN_KEY),
  user: JSON.parse(getFromStorage(USER_KEY) || 'null'),

  get isAuthenticated() {
    return !!this.token
  },

  login(token, user, persistent) {
    this.token = token
    this.user = user
    const storage = persistent ? localStorage : sessionStorage
    storage.setItem(TOKEN_KEY, token)
    storage.setItem(USER_KEY, JSON.stringify(user))
  },

  logout() {
    this.token = null
    this.user = null
    localStorage.removeItem(TOKEN_KEY)
    sessionStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    sessionStorage.removeItem(USER_KEY)
  },
})
