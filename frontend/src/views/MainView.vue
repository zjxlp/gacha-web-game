<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { authStore } from '@/stores/authStore'



const router = useRouter()
const showMenu = ref(false)

const menuItems = [
  // { name: 'castle', label: '城堡', icon: '🏰' },
  { name: 'character', label: '角色', icon: '👤' },
  { name: 'guild', label: '协会', icon: '🛡️' },
  { name: 'shop', label: '商城', icon: '🛒' },
]

const popupMenuItems = [
  { name: 'settings', label: '设置', icon: '⚙️' },
  { name: 'bag', label: '背包', icon: '🎒' },
]

function navigateTo(page: string) {
  if (page === 'castle') {
    router.push('/game')
  } else {
    router.push(`/game/${page}`)
  }
}

function toggleMenu() {
  showMenu.value = !showMenu.value
}

function goToPopup(page: string) {
  showMenu.value = false
  router.push(`/game/${page}`)
}
</script>

<template>
  <div class="main-game">
    <div class="feature-container">
      <div class="currency-bar">
        <div class="currency-item">
          <span>金币</span>
          <span>{{ authStore.gold }}</span>
        </div>
        <div class="currency-item">
          <span>宝石</span>
          <span>{{ authStore.gems }}</span>
        </div>
      </div>
    </div>

    <div v-if="showMenu" class="menu-overlay" @click="toggleMenu"></div>
    <transition name="slide-up">
      <div v-if="showMenu" class="popup-menu" @click.stop>
        <button 
          v-for="item in popupMenuItems" 
          :key="item.name"
          class="popup-item"
          @click="goToPopup(item.name)"
        >
          <span class="popup-icon">{{ item.icon }}</span>
          <span class="popup-label">{{ item.label }}</span>
        </button>
      </div>
    </transition>

    <nav class="bottom-nav">
      <button 
        v-for="item in menuItems" 
        :key="item.name"
        class="nav-item"
        :class="{ active: item.name === 'castle' }"
        @click="navigateTo(item.name)"
      >
        <span class="nav-icon">{{ item.icon }}</span>
        <span class="nav-label">{{ item.label }}</span>
      </button>
      <button 
        class="nav-item menu-btn"
        :class="{ active: showMenu }"
        @click="toggleMenu"
      >
        <span class="nav-icon">☰</span>
        <span class="nav-label">菜单</span>
      </button>
    </nav>
  </div>
</template>

<style scoped>
.main-game {
  min-height: 100vh;
  width: 100vw;
  background: linear-gradient(180deg, #1a0a2e 0%, #16213e 50%, #0f0f23 100%);
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  padding-bottom: 70px;
}

.feature-container {
  position: fixed;
  right: 20px;
  bottom: 90px;
  width: 200px;
  height: 220px;
}

.bottom-nav {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  justify-content: space-around;
  background: transparent;
  padding: 10px 0;
}

.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  background: none;
  border: none;
  color: white;
  cursor: pointer;
  padding: 8px 16px;
  border-radius: 10px;
  transition: background 0.2s;
}

.nav-item:hover {
  background: rgba(255, 255, 255, 0.1);
}

.nav-item.active {
  background: rgba(139, 92, 246, 0.3);
}

.nav-icon {
  font-size: 24px;
}

.nav-label {
  font-size: 12px;
}

.currency-bar {
  position: fixed;
  top: 10px;
  right: 10px;
  display: flex;
  gap: 16px;
  z-index: 100;
}

.currency-item {
  display: flex;
  align-items: center;
  gap: 4px;
  background: rgba(0, 0, 0, 0.6);
  padding: 6px 12px;
  border-radius: 20px;
  backdrop-filter: blur(10px);
}

.menu-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: transparent;
  z-index: 190;
}

.popup-menu {
  position: fixed;
  bottom: 80px;
  right: 20px;
  background: rgba(0, 0, 0, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 12px;
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  backdrop-filter: blur(15px);
  z-index: 200;
  box-shadow: 0 -4px 20px rgba(0, 0, 0, 0.5);
}

.popup-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 24px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 8px;
  color: white;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
  text-align: left;
}

.popup-item:hover {
  background: rgba(255, 255, 255, 0.15);
  border-color: rgba(255, 255, 255, 0.2);
}

.popup-icon {
  font-size: 18px;
}

.popup-label {
  font-size: 14px;
}

.slide-up-enter-active,
.slide-up-leave-active {
  transition: all 0.3s ease;
}

.slide-up-enter-from,
.slide-up-leave-to {
  opacity: 0;
  transform: translateY(20px);
}
</style>