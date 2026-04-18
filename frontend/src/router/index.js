import { createRouter, createWebHistory } from 'vue-router'
import { authStore } from '../store/auth'
import AuthView from '../views/AuthView.vue'
import HomeView from '../views/HomeView.vue'

const routes = [
  { path: '/auth', component: AuthView, meta: { guest: true } },
  { path: '/', component: HomeView, meta: { requiresAuth: true } },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  if (to.meta.requiresAuth && !authStore.isAuthenticated) return '/auth'
  if (to.meta.guest && authStore.isAuthenticated) return '/'
})

export default router
