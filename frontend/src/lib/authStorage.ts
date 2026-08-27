import axios from 'axios'
import { authStore, setUserId, setLoginStatus, refreshAsset } from '@/stores/authStore'
import router from '@/router'

export interface PlayerData {
  nickname: string
  settings: { volume: number }
  lastLoginAt: number
}

export interface StoredUser {
  username: string
  passwordHash: string
  playerData: PlayerData
}

const STORAGE_TOKEN = 'gacha_jwt_token'
const STORAGE_CURRENT = 'gacha_current_user'


export function hasValidSession(): boolean {
  return !!localStorage.getItem(STORAGE_TOKEN)
}

export function getCurrentUsername(): string | null {
  return localStorage.getItem(STORAGE_CURRENT)
}

export async function register(username: string, password: string): Promise<true | 'exists' | 'ip_limit' | 'too_fast' | 'full'> {
  try {
    const response = await axios.post('/api/auth/register', {
      username,
      password,
    })
    
    const data = response.data
    
    if (data.status === 'Exist') {
      return 'exists'
    }
    if (data.status === 'IPLimit') {
      return 'ip_limit'
    }
    if (data.status === 'TooFast') {
      return 'too_fast'
    }
    if (data.status === 'Full') {
      return 'full'
    }
    
    localStorage.setItem(STORAGE_TOKEN, data.token)
    localStorage.setItem(STORAGE_CURRENT, data.userId.toString())
    
    return true
  } catch {
    throw new Error('注册失败，请稍后重试')
  }
}

export async function login(username: string, password: string): Promise<true | 'no_user' | 'bad_password' | 'network_error'> {
  try {
    const response = await axios.post('/api/auth/login', {
      username,
      password,
    })
    if (response.data.status === 'PasswordError') {
      return 'bad_password'
    }else if (response.data.status === 'NoUser') {
      return 'no_user'
    }else if (response.data.status === 'NetworkError') {
      return 'network_error'
    }
    
    const data = response.data
    localStorage.setItem(STORAGE_TOKEN, data.token)
    localStorage.setItem(STORAGE_CURRENT, data.userId.toString())

    // 方案 A：JWT 只做身份（userId），金/钻立刻调后端接口查真余额
    // → 不再靠 parseJwt(data.token).gold/gems（那是登录那一刻的旧快照，永远不变）
    setUserId(data.userId, 0, 0) // 先占位 userId，下面 refreshAsset 异步填真实值
    refreshAsset().catch(() => {})
    localStorage.setItem('gold', '0')
    localStorage.setItem('gems', '0')

    return true
  } catch {
    throw new Error('登录失败，请稍后重试')
  }
}

export function startGame() {
  if(authStore.userId !== null) {
    refreshAsset().catch(() => {}) // 进入游戏页立刻刷新真余额（兜底）
    return router.push(`/game`)
  }else{
    const tempId = localStorage.getItem(STORAGE_CURRENT)
    if (tempId !== null) {
      // 方案 A：不从 localStorage.gold/gems 读（那是历史缓存），占位 userId 后立刻调后端接口查
      setUserId(Number(tempId), 0, 0)
      refreshAsset().catch(() => {})
      return router.push(`/game`)
    }else{
      return setLoginStatus(false)
    }
  }
}

// export function saveUserPatch(username: string, patch: Partial<Pick<StoredUser, 'playerData'>>): void {
//   // 预留：未来可以调用后端 API 保存用户数据
// }