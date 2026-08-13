<script setup lang="ts">
</script>

<template>
  <div class="content-page">
    <div class="empty-state">
      <div class="icon">💎</div>
      <p>宝石商品</p>
      <p class="hint">功能开发中...</p>
    </div>
  </div>
</template>

<style scoped>
.content-page {
  width: 100%;
  height: 100%;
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