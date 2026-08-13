import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '@/views/login/LoginView.vue'
import LoadingView from '@/views/LoadingView.vue'
import MainView from '@/views/MainView.vue'
import CharacterView from '@/views/character/CharacterView.vue'
import GuildView from '@/views/GuildView.vue'
import ShopView from '@/views/ShopView.vue'
import SettingsView from '@/views/menu/SettingsView.vue'
import BagView from '@/views/menu/BagView.vue'
import GoldContent from '@/views/shop/GoldContent.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      // redirect: () => (hasValidSession() ? '/game' : '/login'),
      redirect: '/loading', //loading页面作为初始页面
    },
    {
      path: '/login',
      name: 'login',
      component: LoginView,
      meta: { public: true },
    },
    {
      path: '/loading',
      name: 'loading',
      component: LoadingView,
      meta: { public: true },
    },
    {
      path: '/game',
      name: 'game',
      component: MainView,
      meta: { requiresAuth: true },
    },
    {
      path: '/game/character',
      name: 'character',
      component: CharacterView,
      meta: { requiresAuth: true },
    },
    {
      path: '/game/guild',
      name: 'guild',
      component: GuildView,
      meta: { requiresAuth: true },
    },
    {
      path: '/game/shop',
      name: 'shop',
      component: ShopView,
      meta: { requiresAuth: true },
    },
    {
      path: '/game/settings',
      name: 'settings',
      component: SettingsView,
      meta: { requiresAuth: true },
    },
    {
      path: '/game/bag',
      name: 'bag',
      component: BagView,
      meta: { requiresAuth: true },
    },
    {
      path: '/game/gold/shop',
      name: 'goldShop',
      component: GoldContent,
      meta: { requiresAuth: true },
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/',
    },
  ],
})

import { authStore, setUserId } from '@/stores/authStore'

function parseJwt(token: string): any {
  try {
    const base64Url = token.split('.')[1]
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
    const jsonPayload = decodeURIComponent(
      atob(base64).split('').map(c => 
        '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2)
      ).join('')
    )
    return JSON.parse(jsonPayload)
  } catch {
    return null
  }
}

// 路由守卫
// 检查登录状态并重定向，重新读取本地token用户信息
router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('gacha_jwt_token')
  
  if (token) {
    const payload = parseJwt(token)
    if (payload && payload.userId) {
      setUserId(Number(payload.userId), Number(payload.gold), Number(payload.gems))
      if (to.name === 'loading') {
        next('/game')
        return
      }
      next()
      return
    }
  }
  
  // 未登录用户
  if (to.meta.requiresAuth && !authStore.loginStatus) {
    next('/loading')  // 跳转到 loading（不是 login）
  } else {
    next()
  }
})

export default router
