import { reactive } from 'vue'
import axios from 'axios'

export const authStore = reactive({
  loginStatus: false,
  userId: null as number | null,
  gold: 0,
  gems: 0,
})

export function setLoginStatus(status: boolean) {
  authStore.loginStatus = status
}

export function setUserId(userId: number, gold: number, gems: number) {
  authStore.userId = userId
  authStore.loginStatus = true
  authStore.gold = gold
  authStore.gems = gems
}

export function addGold(amount: number) {
  authStore.gold += amount
}

export function addGems(amount: number) {
  authStore.gems += amount
}

/**
 * 方案 A：从后端 GET /api/auth/user/asset 读真余额（gold+gems），直接写 authStore
 * 解决根因：JWT payload 里的 gold/gems 是登录那一刻的旧快照，永远不变，刷新页面就盖回来
 * 触发时机：登录成功后 / 路由守卫 beforeEach 进入 /game** 时 / 购买成功兜底
 */
export async function refreshAsset(): Promise<{ ok: boolean; gold?: number; gems?: number }> {
  if (!authStore.userId) {
    return { ok: false }
  }
  try {
    const resp = await axios.get('/api/auth/user/asset', {
      params: { userId: authStore.userId }, // 兜底：如果 Gateway 没塞 X-User-Id header，query 也能带
      timeout: 5000,
    })
    const data = resp.data || {}
    if (data && typeof data.gold === 'number') {
      authStore.gold = data.gold
    }
    if (data && typeof data.gems === 'number') {
      authStore.gems = data.gems
    }
    return {
      ok: !!data?.ok,
      gold: typeof data.gold === 'number' ? data.gold : undefined,
      gems: typeof data.gems === 'number' ? data.gems : undefined,
    }
  } catch (e) {
    // 后端故障时不抛出打断主流程，保持 authStore 当前值（可能是上一次的值）
    return { ok: false }
  }
}