<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

function goBack() {
  router.push('/game')
}
</script>

<template>
  <div class="page-container">
    <header class="page-header">
      <button class="back-btn" @click="goBack">← 返回</button>
      <h1>⚙️ 设置</h1>
    </header>
    
    <main class="page-content">
      <div class="empty-state">
        <div class="icon">⚙️</div>
        <p>设置</p>
        <p class="hint">功能开发中...</p>
      </div>
    </main>
  </div>
</template>

<style scoped>
.page-container {
  min-height: 100vh;
  width: 100vw;
  background: linear-gradient(180deg, #1a0a2e 0%, #16213e 50%, #0f0f23 100%);
  color: white;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  background: rgba(0, 0, 0, 0.3);
}

.back-btn {
  display: flex;
  align-items: center;
  gap: 8px; 
  padding: 8px 16px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 8px;
  color: white;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.back-btn:hover {
  background: rgba(255, 255, 255, 0.2);
}

.page-header h1 {
  font-size: 18px;
  margin: 0;
}

.page-content {
  padding: 24px;
  height: calc(100vh - 60px);
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.empty-state .icon {
  font-size: 80px;
  margin-bottom: 24px;
}

.empty-state p {
  margin: 8px 0;
  font-size: 18px;
}

.empty-state .hint {
  color: rgba(255, 255, 255, 0.5);
  font-size: 14px;
}
</style>