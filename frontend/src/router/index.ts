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

import { authStore, setUserId, refreshAsset } from '@/stores/authStore'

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
// 检查登录状态并重定向，JWT 只用来取 userId（身份），gold/gems 改为调 refreshAsset() 从后端查真余额
// → 解决：JWT payload 的 gold/gems 是登录那一刻的旧快照，之前每次切路由都被 setUserId 盖回旧值
router.beforeEach(async (to, _from, next) => {
  const token = localStorage.getItem('gacha_jwt_token')

  if (token) {
    const payload = parseJwt(token)
    if (payload && payload.userId) {
      // JWT 只存 userId（金/钻不再从 payload 读，防止旧快照覆盖真余额）
      if (typeof authStore.userId !== 'number' || authStore.userId !== Number(payload.userId)) {
        setUserId(Number(payload.userId), 0, 0) // 先占位 userId，真金/钻下面 refreshAsset 填
      }
      // 核心：只要是进入游戏页路由，调后端接口拿真余额（gold/gems）写 authStore
      // JWT 签发后不会变，不从 payload.gold/gems 读了
      if (to.path.startsWith('/game') || to.name === 'game' || to.name === 'loading') {
        // 不阻塞 next()，后台异步刷新（接口慢也不卡页面），authStore 响应式更新顶栏立刻刷新
        refreshAsset().catch(() => {})
      }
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
