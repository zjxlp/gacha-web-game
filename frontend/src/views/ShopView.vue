<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import AllContent from './shop/AllContent.vue'
import GoldContent from './shop/GoldContent.vue'
import GemContent from './shop/GemContent.vue'
import SpecialContent from './shop/SpecialContent.vue'

const router = useRouter()

const menuItems = [
  { id: 'all', name: '网购', icon: '📦' },
  { id: 'gold', name: '日常', icon: '💰' },
  { id: 'gem', name: '特殊', icon: '💎' },
  { id: 'special', name: '限时特惠', icon: '🎁' },
]

const activeMenu = ref('all')

const activeMenuName = computed(() => {
  const item = menuItems.find(item => item.id === activeMenu.value)
  return item ? item.name : '商城'
})

function selectMenu(id: string) {
  activeMenu.value = id
}

function goBack() {
  router.push('/game')
}
</script>

<template>
  <div class="page-container">
    <aside class="sidebar">
      <button class="back-btn" @click="goBack">← 返回</button>
      <nav class="sidebar-nav">
        <button
          v-for="item in menuItems"
          :key="item.id"
          :class="['nav-item', { active: activeMenu === item.id }]"
          @click="selectMenu(item.id)"
        >
          {{ item.icon }} {{ item.name }}
        </button>
      </nav>
    </aside>

    <main class="main-content">
      <header class="page-header">
        <h1>{{ activeMenuName }}</h1>
      </header>

      <div class="content-area">
        <AllContent v-if="activeMenu === 'all'" />
        <GoldContent v-else-if="activeMenu === 'gold'" />
        <GemContent v-else-if="activeMenu === 'gem'" />
        <SpecialContent v-else-if="activeMenu === 'special'" />
      </div>
    </main>
  </div>
</template>

<style scoped>
.page-container {
  display: flex;
  min-height: 100vh;
  width: 100vw;
  background: #ffffff;
  color: #333333;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  overflow: hidden;
}

.sidebar {
  width: 200px;
  background: #f8f9fa;
  border-right: 1px solid #e9ecef;
  border-left: 1px solid #e9ecef;
  display: flex;
  flex-direction: column;
  padding: 16px;
}

.sidebar-nav {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: #ffffff;
  border: 1px solid #dee2e6;
  border-radius: 8px;
  color: #495057;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
  text-align: left;
}

.nav-item:hover {
  background: #e9ecef;
  color: #212529;
}

.nav-item.active {
  background: #646cff;
  color: white;
  border-color: #646cff;
}

.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
}

.page-header {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 16px;
  background: transparent;
  position: sticky;
  top: 0;
  z-index: 10;
}

.content-area {
  flex: 1;
  padding: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.back-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px;
  background: #ffffff;
  border: 1px solid #dee2e6;
  border-radius: 8px;
  color: #495057;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 16px;
}

.back-btn:hover {
  background: #e9ecef;
}

.page-header h1 {
  font-size: 18px;
  margin: 0;
}
</style>