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
      <button class="back-btn" @click="goBack">
        ← 返回
      </button>
      <h1>🛡️ 协会</h1>
      <div class="spacer"></div>
    </header>
    
    <main class="page-content">
      <div class="empty-state">
        <div class="icon">🏢</div>
        <p>协会页面</p>
        <p class="hint">功能开发中...</p>
      </div>
    </main>
  </div>
</template>

<style scoped>
.page-container {
  min-height: 100vh;
  background: linear-gradient(180deg, #1a0a2e 0%, #16213e 100%);
  color: white;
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
  border: none;
  border-radius: 8px;
  color: white;
  font-size: 14px;
  cursor: pointer;
  transition: background 0.2s;
}

.back-btn:hover {
  background: rgba(255, 255, 255, 0.2);
}

.page-header h1 {
  font-size: 18px;
  margin: 0;
}

.spacer {
  width: 80px;
}

.page-content {
  padding: 24px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 400px;
}

.empty-state .icon {
  font-size: 64px;
  margin-bottom: 16px;
}

.empty-state p {
  margin: 8px 0;
  font-size: 16px;
}

.empty-state .hint {
  color: rgba(255, 255, 255, 0.5);
  font-size: 14px;
}
</style>