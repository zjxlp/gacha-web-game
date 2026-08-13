import { reactive } from 'vue'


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