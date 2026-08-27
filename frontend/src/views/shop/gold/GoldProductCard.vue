<script setup lang="ts">
import type { ShopItem } from '@/types/goldShop'

const props = defineProps<{
  item: ShopItem
}>()

const emit = defineEmits<{
  (e: 'click', item: ShopItem): void
}>()
</script>

<template>
  <div class="product-card" @click="emit('click', props.item)">
    <div class="product-image">
      <img :src="`/static/items/${props.item.icon}`" class="product-icon" />
    </div>
    <div class="product-info">
      <span class="product-tag">限时秒杀</span>
      <h3 class="product-name">{{ props.item.name }}</h3>
      <p class="product-desc">{{ props.item.description }}</p>
      <div class="product-price">
        <span class="seckill-price">¥{{ props.item.price }}</span>
        <span class="original-price">¥{{ props.item.originalPrice }}</span>
      </div>
      <div class="product-footer">
        <span class="product-progress">
          已抢{{ props.item.total > 0 ? Math.round(props.item.sold / props.item.total * 100) : 0 }}%
        </span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.product-card {
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
  transition: all 0.3s ease;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 420px;
}

.product-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.12);
}

.product-image {
  width: 100%;
  height: 200px;
  flex-shrink: 0;
  background: linear-gradient(135deg, #f5f5f5 0%, #eeeeee 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.product-icon {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.product-card:hover .product-icon {
  transform: scale(1.1);
  transition: transform 0.3s ease;
}

.product-info {
  padding: 16px;
  display: flex;
  flex-direction: column;
  flex: 1;
  overflow: hidden;
}

.product-tag {
  display: inline-block;
  padding: 2px 8px;
  background: rgba(255, 60, 56, 0.1);
  color: #ff3c38;
  font-size: 12px;
  border-radius: 4px;
  margin-bottom: 8px;
  align-self: flex-start;
}

.product-name {
  font-size: 16px;
  font-weight: 500;
  margin: 0 0 4px;
  color: #121212;
  line-height: 1.3;
  max-height: 2.6em;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.product-desc {
  font-size: 13px;
  color: #999;
  margin: 0 0 12px;
  line-height: 1.4;
  max-height: 2.8em;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.product-price {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-top: auto;
}

.seckill-price {
  font-size: 20px;
  font-weight: bold;
  color: #ff3c38;
}

.original-price {
  font-size: 13px;
  color: #bbb;
  text-decoration: line-through;
}

.product-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
}

.product-progress {
  font-size: 12px;
  color: #666;
}
</style>
