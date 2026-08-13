import { reactive } from 'vue'

// 游戏状态管理
export const gameStore = reactive({
    gold: 1000,
    gems: 100,
})

export function addGold(amount: number) {
    gameStore.gold += amount
}

export function addGems(amount: number) {
    gameStore.gems += amount
}
