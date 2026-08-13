<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { authStore } from '@/stores/authStore'

const router = useRouter()

interface CharacterItem {
  characterId: number
  name: string
  rarity: number
  level: number
  power: number
  element: string
  iconUrl: string
  character1Url: string
  attack: number
  defense: number
  hp: number
  experience: number
  evolutionLevel: number
  friendship: number
}

const characters = ref<CharacterItem[]>([])
const selectedCharacterId = ref<number | null>(null)
const sidebarCollapsed = ref(false)

const selectedCharacter = computed(() => {
  console.log(characters.value.find(c => c.characterId === selectedCharacterId.value) || characters.value[0])
  return characters.value.find(c => c.characterId === selectedCharacterId.value) || characters.value[0]
})

function selectCharacter(character: CharacterItem) {
  selectedCharacterId.value = character.characterId
  onCharacterChange(character)
}

// 切换人物暂未完成，后续完成
function onCharacterChange(character: CharacterItem) {
  console.log('切换人物:', character.name)
}

function toggleSidebar() {
  sidebarCollapsed.value = !sidebarCollapsed.value
}

// function getElementColor(element: string): string {
//   const colors: Record<string, string> = {
//     '风': '#87CEEB',
//     '岩': '#CD853F',
//     '雷': '#9370DB',
//     '水': '#4169E1',
//     '火': '#FF6347',
//     '冰': '#00CED1',
//     '草': '#32CD32'
//   }
//   return colors[element] || '#FFFFFF'
// }

function getRarityStars(rarity: number): string {
  return '★'.repeat(rarity)
}

function goBack() {
  router.push('/game')
}

onMounted(async () => {
  try {
    const userId = authStore.userId
    if (userId) {
      const { data } = await axios.get(`/api/bag/character/${userId}`)
      if (data && data.length > 0) {
        characters.value = data
        selectedCharacterId.value = data[0].characterId
      }
    }
  } catch (error) {
    console.error('获取角色列表失败:', error)
  }
})
</script>

<template>
  <div class="character-container">
    <div class="main-area">
      <header class="main-header">
        <button class="back-btn" @click="goBack">←</button>
        <div class="header-info">
          <span class="character-title">{{ selectedCharacter?.name || '角色' }}</span>
          <span class="character-stars">{{ selectedCharacter ? getRarityStars(selectedCharacter.rarity) : '' }}</span>
        </div>
      </header>

      <div class="character-display-area">
        <div class="background-layer"></div>
        
        <div class="character-puppet-layer">
          <div v-if="selectedCharacter" class="character-placeholder">
            <img 
              :src="`/static/characters/${selectedCharacter.iconUrl}`"
              class="character-image"
            />
          </div>
          <div v-else class="character-placeholder locked">
            <span class="lock-icon">🔒</span>
          </div>
        </div>

        <div class="left-buttons">
          <button class="action-btn constellation-btn">
            <span class="btn-icon">⭐</span>
            <span class="btn-label">命座</span>
            <span class="btn-value">{{ selectedCharacter?.evolutionLevel || 0 }}</span>
          </button>
          <button class="action-btn info-btn">
            <span class="btn-icon">ℹ️</span>
            <span class="btn-label">{{ selectedCharacter?.name || '角色' }}</span>
          </button>
          <button class="action-btn power-btn">
            <span class="btn-icon">⚔️</span>
            <span class="btn-label">战力</span>
            <span class="btn-value">{{ selectedCharacter?.power || 0 }}</span>
          </button>
          <button class="action-btn costume-btn">
            <span class="btn-icon">👗</span>
            <span class="btn-label">时装</span>
          </button>
          <button class="action-btn train-btn">
            <span class="btn-icon">⬇️</span>
            <span class="btn-label">前往培养</span>
          </button>
        </div>
      </div>
    </div>

    <button 
      class="sidebar-toggle" 
      @click="toggleSidebar"
      :class="{ collapsed: sidebarCollapsed }"
    >
      <span class="toggle-icon">{{ sidebarCollapsed ? '◀' : '▶' }}</span>
    </button>

    <aside class="sidebar" :class="{ collapsed: sidebarCollapsed }">
      <div class="sidebar-header">
        <span class="sidebar-title">角色总览</span>
        <span class="sidebar-subtitle">已获得 {{ characters.length }} / {{ characters.length }}</span>
      </div>

      <div class="characters-grid">
        <div 
          v-for="character in characters" 
          :key="character.characterId"
          class="character-item"
          :class="{ 
            selected: character.characterId === selectedCharacterId,
            obtained: true
          }"
          @click="selectCharacter(character)"
        >
          <div class="character-card">
            <div class="card-image-wrapper">
              <!-- :src=是动态绑定的图片路径，根据character.iconUrl生成 -->
              <img :src="`/static/characters/${character.iconUrl}`" class="card-image"/>
              <div class="card-level">Lv.{{ character.level }}</div>
              <div class="card-rarity" :style="{ color: character.rarity >= 5 ? '#ffd700' : '#9ca3af' }">
                {{ getRarityStars(character.rarity) }}
              </div>
            </div>
            <div class="card-name">{{ character.name }}</div>
          </div>
        </div>
      </div>
    </aside>
  </div>
</template>

<style scoped>
/* 容器 */
.character-container {
  min-height: 100vh;
  width: 100vw;
  display: flex;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  overflow: hidden;
}

/* 左侧主区域 */
.main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #ffffff;
  position: relative;
}

/* 顶部导航 */
.main-header {
  display: flex;
  align-items: center;
  padding: 16px 24px;
  background: rgba(0, 0, 0, 0.85);
}

.back-btn {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  border: none;
  color: white;
  font-size: 20px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
}

.header-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.character-title {
  color: white;
  font-size: 20px;
  font-weight: bold;
}

.character-stars {
  color: #ffd700;
  font-size: 16px;
}

/* 人物展示区域 */
.character-display-area {
  flex: 1;
  position: relative;
  overflow: hidden;
}

/* 背景层 */
.background-layer {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image: url('/static/backgrounds/characterBackground.jpg');
  background-size: cover;        /* 图片覆盖整个区域 */
  background-position: center;   /* 图片居中显示 */
  background-repeat: no-repeat;  
}

/* 人物层 */
.character-puppet-layer {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.character-placeholder {
  width: 300px;
  height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.character-image {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.character-placeholder.locked {
  background: rgba(0, 0, 0, 0.1);
  border-radius: 16px;
}

.lock-icon {
  font-size: 48px;
  opacity: 0.5;
}

/* 左侧按钮栏 */
.left-buttons {
  position: absolute;
  left: 24px;
  top: 50%;
  transform: translateY(-50%);
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.action-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 12px 16px;
  background: rgba(0, 0, 0, 0.7);
  border-radius: 12px;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
  min-width: 80px;
}

.action-btn:hover {
  background: rgba(0, 0, 0, 0.9);
  transform: translateX(4px);
}

.action-btn.train-btn {
  background: linear-gradient(135deg, #ff6b35, #f7931e);
}

.btn-icon {
  font-size: 20px;
}

.btn-label {
  color: rgba(255, 255, 255, 0.8);
  font-size: 12px;
}

.btn-value {
  color: #ffd700;
  font-size: 14px;
  font-weight: bold;
}

/* 侧边栏收缩按钮 */
.sidebar-toggle {
  position: fixed;
  right: 320px;
  top: 50%;
  transform: translateY(-50%);
  width: 24px;
  height: 60px;
  background: rgba(0, 0, 0, 0.6);
  border: none;
  border-radius: 8px 0 0 8px;
  color: white;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
  transition: all 0.3s;
  box-shadow: -2px 0 10px rgba(0, 0, 0, 0.3);
}

.sidebar-toggle:hover {
  background: rgba(0, 0, 0, 0.8);
}

.sidebar-toggle.collapsed {
  right: 0;
  border-radius: 8px 0 0 8px;
}

.toggle-icon {
  font-size: 12px;
}

/* 右侧侧边栏 */
.sidebar {
  width: 320px;
  background: rgba(0, 0, 0, 0.9);
  display: flex;
  flex-direction: column;
  transition: all 0.3s;
  position: absolute;
  right: 0;
  top: 0;
  bottom: 0;
}

.sidebar.collapsed {
  transform: translateX(320px);
}

/* 侧边栏头部 */
.sidebar-header {
  padding: 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.sidebar-title {
  display: block;
  color: white;
  font-size: 16px;
  font-weight: bold;
}

.sidebar-subtitle {
  display: block;
  color: rgba(255, 255, 255, 0.6);
  font-size: 12px;
  margin-top: 4px;
}

/* 角色网格 */
 .characters-grid {
  width: 100%;           /* 占满侧边栏 */
  min-height: 0;         /* 允许滚动 */
  padding: 16px;         /* 外层边距 */
  display: grid;
  grid-template-columns: repeat(3, 80px);  /* 固定3列，每列80px */
  gap: 12px;             /* 卡片间距 */
  justify-content: space-between;  /* 卡片均匀分布 */
  overflow-y: auto;
}

/* 角色卡片 */
.character-item {
  cursor: pointer;
  border-radius: 8px;
  transition: all 0.2s;
  padding: 4px;
  border: 1px solid rgba(255, 255, 255, 0.1);

}

.character-item:hover {
  background: rgba(255, 255, 255, 0.1);
}

.character-item.selected {
  /* background: rgba(255, 215, 0, 0.2); */
  border: 1px solid rgba(255, 215, 0, 0.5);
}

.character-item.locked {
  opacity: 0.5;
}

.character-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.card-image-wrapper {
  position: relative;
  width: 80px;
  height: 80px;
  border-radius: 8px;
  overflow: hidden;
}

.card-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.card-image.empty {
  background: rgba(255, 255, 255, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty-icon {
  font-size: 24px;
}

.card-level {
  position: absolute;
  bottom: 2px;
  right: 2px;
  background: rgba(0, 0, 0, 0.7);
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 10px;
  color: white;
}

.card-rarity {
  position: absolute;
  top: 2px;
  right: 2px;
  font-size: 10px;
}

.card-name {
  color: white;
  font-size: 12px;
  text-align: center;
  max-width: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 滚动条样式 */
.characters-grid::-webkit-scrollbar {
  width: 4px;
}

.characters-grid::-webkit-scrollbar-track {
  background: rgba(255, 255, 255, 0.05);
}

.characters-grid::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.2);
  border-radius: 2px;
}
</style>