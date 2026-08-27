<script setup lang="ts">
import type { ShopItem } from '@/types/goldShop'
import GoldProductCard from './GoldProductCard.vue'

defineProps<{
  keyword: string
  results: ShopItem[]
}>()

const emit = defineEmits<{
  (e: 'back'): void
  (e: 'open-item', item: ShopItem): void
}>()
</script>

<template>
  <div class="search-result-page">
    <div class="page-top">
      <button class="back-btn" @click="emit('back')">← 返回</button>
      <h2 class="page-title">搜索："{{ keyword }}"</h2>
    </div>

    <div v-if="results.length === 0" class="empty-wrap">
      <div class="empty-state">
        <div class="empty-icon">🔍</div>
        <p class="empty-title">无此商品</p>
        <p class="empty-hint">没有找到和 "{{ keyword }}" 相关的商品，换个关键词试试</p>
        <button class="primary-btn" @click="emit('back')">返回商城</button>
      </div>
    </div>

    <div v-else class="result-summary">
      共找到 {{ results.length }} 件相关商品
    </div>

    <div v-if="results.length > 0" class="products-grid">
      <GoldProductCard
        v-for="item in results"
        :key="item.itemId"
        :item="item"
        @click="emit('open-item', item)"
      />
    </div>
  </div>
</template>

<style scoped>
.search-result-page {
  width: 100%;
}

.page-top {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 24px;
  padding: 8px 4px;
}

.back-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px 18px;
  background: #ffffff;
  border: 1px solid #dee2e6;
  border-radius: 8px;
  color: #495057;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.back-btn:hover {
  background: #e9ecef;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
  color: #121212;
  margin: 0;
}

.empty-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 8px;
}

.empty-icon {
  font-size: 72px;
  margin-bottom: 8px;
}

.empty-title {
  font-size: 22px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.empty-hint {
  font-size: 14px;
  color: #999;
  margin: 0 0 20px;
  max-width: 400px;
}

.primary-btn {
  padding: 10px 28px;
  background: linear-gradient(135deg, #ff4340, #ff7a45);
  border: none;
  border-radius: 24px;
  color: white;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
}

.primary-btn:hover {
  opacity: 0.92;
  transform: scale(1.03);
}

.result-summary {
  padding: 10px 4px;
  font-size: 14px;
  color: #666;
  margin-bottom: 16px;
}

.products-grid {
  display: grid;
  grid-template-columns: repeat(1, 1fr);
  gap: 20px;
}

@media (min-width: 640px) {
  .products-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (min-width: 1024px) {
  .products-grid {
    grid-template-columns: repeat(4, 1fr);
  }
}
</style>
