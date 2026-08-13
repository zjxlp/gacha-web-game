<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { authStore } from '@/stores/authStore'

const router = useRouter()

// 分类数据
const categories = [
  { id: 0, name: '全部', icon: '🎒' },
  { id: 1, name: '承载物', icon: '⚔️' },
  { id: 2, name: '消耗品', icon: '🧪' },
  { id: 3, name: '材料', icon: '✨' },
  { id: 4, name: '道具', icon: '🎁' },
]

const activeCategory = ref(0)
const items = ref<any[]>([])
const userId = authStore.userId
const selectedItem = ref<any>(null)


onMounted(async () => {
  try {
    const { data } = await axios.get(`/api/bag/backpack/${userId}`)

    // 转换数据格式以匹配前端期望
    items.value = data.map((item: any) => ({
      id: item.id || item.itemId || Math.random().toString(36).substr(2, 9),
      name: item.name || '未知物品',
      icon: item.icon || '📦',
      iconUrl: item.iconUrl || item.imageUrl || null,
      rarity: item.rarity || item.itemType || 0,
      count: item.quantity || item.count || 0,
      category: item.itemType || item.category || 5,
      description: item.description || '',
      effect: item.effect || ''
    }))

    if (items.value.length > 0) {
      selectedItem.value = items.value[0]
    }
  } catch (error) {
    console.error('获取背包数据失败:', error)
    // 设置空物品为选中项
    selectedItem.value = items.value[0]
  }
})

// 筛选后的物品
const filteredItems = computed(() => {
  if (activeCategory.value === 0) return items.value
  return items.value.filter(item => item.category === activeCategory.value)
})

// 当前选中分类名称
const currentCategoryName = computed(() => {
  const category = categories.find(cat => cat.id === activeCategory.value)
  return category?.name || '全部'
})

// 选择分类
function selectCategory(id: number) {
  activeCategory.value = id
}

// 选择物品
function selectItem(item: typeof items.value[0]) {
  selectedItem.value = item
}

// 使用物品
function useItem() {
  console.log('使用物品:', selectedItem.value.name)
}

// 获取稀有度颜色
function getRarityColor(rarity: number): string {
  const colors: Record<number, string> = {
    1: '#9d9d9d',
    2: '#ffffff',
    3: '#1eff00',
    4: '#0077ff',
    5: '#ff8800'
  }
  return colors[rarity] || '#ffffff'
}

// 获取稀有度边框样式
function getRarityBorder(rarity: number): string {
  const borders: Record<number, string> = {
    1: 'border-gray-400',
    2: 'border-white',
    3: 'border-green-400',
    4: 'border-blue-400',
    5: 'border-orange-400'
  }
  return borders[rarity] || 'border-white'
}

// 获取物品类型名称
function getItemTypeName(itemType: number): string {
  const typeNames: Record<number, string> = {
    1: '承载物',
    3: '消耗品',
    4: '材料',
    5: '道具'
  }
  return typeNames[itemType] || '未知'
}

function goBack() {
  router.push('/game')
}

// 获取物品图片路径
function getItemImage(item: any): string {
  if (item.iconUrl) {
    return `/static/items/${item.iconUrl}`
  }
  return 'data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64"><rect width="64" height="64" fill="%23333" rx="8"/><text x="32" y="40" font-size="24" text-anchor="middle" fill="%23666">📦</text></svg>'
}
</script>


<template>
  <div class="bag-container">
    <!-- 左侧分类栏 -->
    <aside class="category-sidebar">
      <button
        v-for="cat in categories"
        :key="cat.id"
        class="category-item"
        :class="{ active: activeCategory === cat.id }"
        @click="selectCategory(cat.id)"
      >
        <span class="category-icon">{{ cat.icon }}</span>
      </button>
    </aside>

    <!-- 右侧主内容区 -->
    <main class="main-content">
      <!-- 顶部信息栏 -->
      <header class="bag-header">
        <div class="header-left">
          <span class="header-title">背包</span>
          <span class="header-subtitle">{{ currentCategoryName }}</span>
        </div>
        <div class="header-center">
          <div class="resource-item">
            <span class="resource-icon">⭐</span>
            <span class="resource-value">{{ authStore.gold }}</span>
            <button class="resource-add">+</button>
          </div>
          <div class="resource-item">
            <span class="resource-icon">💰</span>
            <span class="resource-value">{{ authStore.gems }}</span>
          </div>
        </div>
        <div class="header-right">
          <button class="close-btn" @click="goBack">✕</button>
        </div>
      </header>

      <!-- 物品区域 -->
      <div class="items-area">
        <!-- 左侧物品列表 -->
        <div class="items-grid">
          <div class="grid-container">
            <div
              v-for="item in filteredItems"
              :key="item.id"
              class="item-card"
              :class="{ selected: selectedItem?.id === item.id, [getRarityBorder(item.rarity)]: true }"
              :style="{ '--rarity-color': getRarityColor(item.rarity) }"
              @click="selectItem(item)"
            >
              <img :src="getItemImage(item)" :alt="item.name" class="item-image" />
              <span class="item-count">{{ item.count }}</span>
              <div class="item-stars">
                <span v-for="i in 5" :key="i" class="star" :class="{ active: i <= item.rarity }">★</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧详情面板 -->
        <aside class="detail-panel" v-if="selectedItem">
          <div class="detail-header">
            <div class="detail-title">
              <span class="detail-name">{{ selectedItem.name }}</span>
              <div class="detail-stars">
                <span v-for="i in 5" :key="i" class="star" :class="{ active: i <= selectedItem.rarity }">★</span>
              </div>
            </div>
            <span class="detail-type">{{ getItemTypeName(selectedItem.category) }}</span>
          </div>

          <div class="detail-icon-wrapper">
            <img :src="getItemImage(selectedItem)" :alt="selectedItem.name" class="detail-image" />
          </div>

          <div class="detail-description">
            <p>{{ selectedItem.description || '未知' }}</p>
            <p v-if="selectedItem.effect" class="detail-effect">{{ selectedItem.effect }}</p>
          </div>

          <div class="detail-source">
            <span class="source-label">来源</span>
          </div>

          <button class="use-btn" @click="useItem">使用</button>
        </aside>
      </div>
    </main>
  </div>
</template>

<style scoped>
.bag-container {
  min-height: 100vh;
  width: 100vw;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f0f23 100%);
  color: white;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: row;
}

.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.bag-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 24px;
  background: transparent;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-title {
  font-size: 18px;
  font-weight: bold;
  color: #fff;
}

.header-subtitle {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.6);
  padding: 2px 8px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 4px;
}

.header-center {
  display: flex;
  gap: 24px;
}

.resource-item {
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(255, 255, 255, 0.08);
  padding: 6px 12px;
  border-radius: 20px;
}

.resource-icon {
  font-size: 16px;
}

.resource-value {
  font-size: 14px;
  font-weight: bold;
  color: #ffd700;
}

.resource-add {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  border: none;
  color: white;
  font-size: 16px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.close-btn {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: white;
  font-size: 16px;
  cursor: pointer;
  transition: all 0.2s;
}

.close-btn:hover {
  background: rgba(255, 255, 255, 0.2);
}

.category-sidebar {
  width: 80px;
  background: linear-gradient(180deg, rgba(30, 30, 50, 0.8) 0%, rgba(20, 20, 40, 0.9) 100%);
  border-right: 1px solid rgba(255, 255, 255, 0.08);
  display: flex;
  flex-direction: column;
  padding: 24px 0 24px 16px;
  gap: 16px;
}

.category-item {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.05);
  border: 2px solid rgba(255, 255, 255, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 24px;
  transition: all 0.3s ease;
  position: relative;
}

.category-item:hover {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.2);
}

.category-item.active {
  background: rgba(255, 255, 255, 0.95);
  border-color: rgba(255, 215, 0, 0.8);
  box-shadow:
    0 0 15px rgba(255, 215, 0, 0.5),
    0 0 30px rgba(255, 215, 0, 0.3),
    inset 0 1px 0 rgba(255, 255, 255, 0.8);
}

.category-item.active .category-icon {
  filter: drop-shadow(0 0 4px rgba(255, 215, 0, 0.8));
}

.items-area {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.items-grid {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
}

.grid-container {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 12px;
  max-width: 600px;
}

.item-card {
  aspect-ratio: 1;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.08);
  border: 2px solid rgba(255, 255, 255, 0.2);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  position: relative;
  transition: all 0.2s;
}

.item-card:hover {
  transform: scale(1.05);
}

.item-card.selected {
  border-color: var(--rarity-color);
  box-shadow: 0 0 12px var(--rarity-color);
}

.item-image {
  width: 70%;
  height: 70%;
  object-fit: contain;
  margin-bottom: 4px;
}

.item-icon {
  font-size: 28px;
  margin-bottom: 4px;
}

.item-count {
  position: absolute;
  bottom: 4px;
  right: 6px;
  font-size: 12px;
  font-weight: bold;
  color: #fff;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.8);
}

.item-stars {
  position: absolute;
  top: 4px;
  right: 4px;
  display: flex;
  gap: 1px;
}

.star {
  font-size: 10px;
  color: rgba(255, 255, 255, 0.3);
}

.star.active {
  color: #ffd700;
}

.detail-panel {
  width: 280px;
  background: rgba(0, 0, 0, 0.6);
  border-left: 1px solid rgba(255, 255, 255, 0.1);
  padding: 20px;
  display: flex;
  flex-direction: column;
}

.detail-header {
  margin-bottom: 16px;
}

.detail-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.detail-name {
  font-size: 18px;
  font-weight: bold;
  color: #fff;
}

.detail-stars {
  display: flex;
  gap: 2px;
}

.detail-stars .star {
  font-size: 14px;
}

.detail-type {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
  padding: 2px 8px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 4px;
}

.detail-icon-wrapper {
  display: flex;
  justify-content: center;
  margin-bottom: 20px;
}

.detail-image {
  width: 100px;
  height: 100px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(255, 136, 0, 0.3), rgba(255, 136, 0, 0.1));
  border: 2px solid rgba(255, 136, 0, 0.5);
  object-fit: contain;
  padding: 8px;
}

.detail-icon {
  width: 100px;
  height: 100px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(255, 136, 0, 0.3), rgba(255, 136, 0, 0.1));
  border: 2px solid rgba(255, 136, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48px;
}

.detail-description {
  margin-bottom: 16px;
}

.detail-description p {
  font-size: 13px;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.8);
  margin: 0 0 8px 0;
}

.detail-effect {
  color: #ffd700 !important;
  font-size: 12px !important;
}

.detail-source {
  margin-bottom: auto;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.source-label {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
  display: flex;
  align-items: center;
  gap: 4px;
}

.source-label::before {
  content: '📍';
}

.use-btn {
  width: 100%;
  padding: 12px;
  border-radius: 8px;
  background: linear-gradient(135deg, #ff8800, #ff6600);
  border: none;
  color: white;
  font-size: 14px;
  font-weight: bold;
  cursor: pointer;
  transition: all 0.2s;
}

.use-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(255, 136, 0, 0.4);
}
</style>