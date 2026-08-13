import axios from 'axios'
import { authStore, setUserId, setLoginStatus } from '@/stores/authStore'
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

//JWT token解析函数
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
    return {}
  }
}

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
  } catch (error) {
    console.error('注册失败:', error)
    throw error
  }
}

export async function login(username: string, password: string): Promise<true | 'no_user' | 'bad_password' | 'network_error'> {
  try {
    const response = await axios.post('/api/auth/login', {
      username,
      password,
    })
    console.log(response.data)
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
    
    // 从 token 中解析 gold 和 gems
    const payload = parseJwt(data.token)
    localStorage.setItem('gold', (payload.gold || 0).toString())
    localStorage.setItem('gems', (payload.gems || 0).toString())
    setUserId(data.userId, payload.gold || 0, payload.gems || 0)
    
    return true
  } catch (error) {
    console.error('登录失败:', error)
    throw error
  }
}

export function startGame() {
  if(authStore.userId !== null) {
    return router.push(`/game`)
  }else{
    const tempId = localStorage.getItem(STORAGE_CURRENT)
    if (tempId !== null) {
      setUserId(Number(tempId), Number(localStorage.getItem('gold') || '0'), Number(localStorage.getItem('gems') || '0'))
      return router.push(`/game`)
    }else{
      return setLoginStatus(false)
    }
  }
}

export function saveUserPatch(username: string, patch: Partial<Pick<StoredUser, 'playerData'>>): void {
  // 预留：未来可以调用后端 API 保存用户数据
  console.log('saveUserPatch:', username, patch)
}