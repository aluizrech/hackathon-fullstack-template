<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../services/api'
import { authStore } from '../store/auth'

const router = useRouter()

const loginForm = ref({ email: '', password: '', keepMeSignedIn: false })
const registerForm = ref({ email: '', username: '', password: '', confirmPassword: '' })
const loginError = ref('')
const registerError = ref('')
const loginLoading = ref(false)
const registerLoading = ref(false)

async function login() {
  loginError.value = ''
  if (!loginForm.value.email || !loginForm.value.password) {
    loginError.value = 'Please fill in all fields.'
    return
  }
  loginLoading.value = true
  try {
    const res = await api.login({
      email: loginForm.value.email,
      password: loginForm.value.password,
      keepMeSignedIn: loginForm.value.keepMeSignedIn,
    })
    authStore.login(res.token, { username: res.username, email: res.email }, loginForm.value.keepMeSignedIn)
    router.push('/')
  } catch (e) {
    loginError.value = e.message || 'Sign in failed.'
  } finally {
    loginLoading.value = false
  }
}

async function register() {
  registerError.value = ''
  if (!registerForm.value.email || !registerForm.value.username || !registerForm.value.password) {
    registerError.value = 'Please fill in all fields.'
    return
  }
  if (registerForm.value.password !== registerForm.value.confirmPassword) {
    registerError.value = 'Passwords do not match.'
    return
  }
  if (registerForm.value.password.length < 6) {
    registerError.value = 'Password must be at least 6 characters.'
    return
  }
  registerLoading.value = true
  try {
    const res = await api.register({
      email: registerForm.value.email,
      username: registerForm.value.username,
      password: registerForm.value.password,
    })
    authStore.login(res.token, { username: res.username, email: res.email }, false)
    router.push('/')
  } catch (e) {
    registerError.value = e.message || 'Registration failed.'
  } finally {
    registerLoading.value = false
  }
}
</script>

<template>
  <div class="page">
    <header>
      <span class="logo">ChatApp</span>
      <nav>
        <a href="#sign-in">Sign in</a>
        <a href="#register">Register</a>
      </nav>
    </header>

    <main>
      <div class="panels">

        <div class="panel" id="sign-in">
          <h2>Sign In</h2>
          <form @submit.prevent="login">
            <label>Email</label>
            <input v-model="loginForm.email" type="email" placeholder="you@example.com" autocomplete="email" />

            <label>Password</label>
            <input v-model="loginForm.password" type="password" placeholder="••••••••" autocomplete="current-password" />

            <label class="checkbox-row">
              <input v-model="loginForm.keepMeSignedIn" type="checkbox" />
              Keep me signed in
            </label>

            <p v-if="loginError" class="error">{{ loginError }}</p>

            <button type="submit" :disabled="loginLoading">
              {{ loginLoading ? 'Signing in…' : 'Sign in' }}
            </button>

            <a class="forgot" href="#">Forgot password?</a>
          </form>
        </div>

        <div class="divider"></div>

        <div class="panel" id="register">
          <h2>Register</h2>
          <form @submit.prevent="register">
            <label>Email</label>
            <input v-model="registerForm.email" type="email" placeholder="you@example.com" autocomplete="email" />

            <label>Username</label>
            <input v-model="registerForm.username" type="text" placeholder="your_username" autocomplete="username" />

            <label>Password</label>
            <input v-model="registerForm.password" type="password" placeholder="••••••••" autocomplete="new-password" />

            <label>Confirm password</label>
            <input v-model="registerForm.confirmPassword" type="password" placeholder="••••••••" autocomplete="new-password" />

            <p v-if="registerError" class="error">{{ registerError }}</p>

            <button type="submit" :disabled="registerLoading">
              {{ registerLoading ? 'Creating account…' : 'Create account' }}
            </button>
          </form>
        </div>

      </div>
    </main>
  </div>
</template>

<style scoped>
* { box-sizing: border-box; }

.page {
  min-height: 100vh;
  background: #181825;
  color: #cdd6f4;
  font-family: sans-serif;
}

header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 1rem 2rem;
  background: #1e1e2e;
  border-bottom: 1px solid #313244;
}

.logo { font-size: 1.25rem; font-weight: 700; color: #89b4fa; }

nav { display: flex; gap: 1.5rem; }
nav a { color: #cdd6f4; text-decoration: none; font-weight: 500; }
nav a:hover { color: #89b4fa; }

main {
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding: 3rem 1rem;
}

.panels {
  display: flex;
  gap: 0;
  background: #1e1e2e;
  border-radius: 12px;
  border: 1px solid #313244;
  overflow: hidden;
  width: 100%;
  max-width: 780px;
}

.panel {
  flex: 1;
  padding: 2rem 2.5rem;
}

.panel h2 {
  margin: 0 0 1.5rem;
  font-size: 1.3rem;
  font-weight: 700;
  color: #cdd6f4;
}

.divider {
  width: 1px;
  background: #313244;
  margin: 2rem 0;
}

form {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

label {
  font-size: 0.85rem;
  font-weight: 600;
  color: #a6adc8;
  margin-top: 0.5rem;
}

input[type="email"],
input[type="text"],
input[type="password"] {
  padding: 0.6rem 0.75rem;
  border-radius: 8px;
  border: 1px solid #45475a;
  background: #313244;
  color: #cdd6f4;
  font-size: 0.95rem;
  outline: none;
  transition: border-color 0.15s;
}

input:focus { border-color: #89b4fa; }

.checkbox-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.9rem;
  color: #cdd6f4;
  cursor: pointer;
  margin-top: 0.25rem;
}

.checkbox-row input { width: auto; margin: 0; cursor: pointer; }

button[type="submit"] {
  margin-top: 1rem;
  padding: 0.65rem;
  background: #89b4fa;
  color: #1e1e2e;
  border: none;
  border-radius: 8px;
  font-size: 0.95rem;
  font-weight: 700;
  cursor: pointer;
  transition: background 0.15s;
}

button[type="submit"]:hover:not(:disabled) { background: #74c7ec; }
button[type="submit"]:disabled { opacity: 0.6; cursor: not-allowed; }

.error {
  color: #f38ba8;
  font-size: 0.85rem;
  margin: 0.25rem 0 0;
}

.forgot {
  font-size: 0.85rem;
  color: #6c7086;
  text-align: center;
  text-decoration: none;
  margin-top: 0.25rem;
}

.forgot:hover { color: #89b4fa; }

@media (max-width: 600px) {
  .panels { flex-direction: column; }
  .divider { width: auto; height: 1px; margin: 0 2rem; }
}
</style>
