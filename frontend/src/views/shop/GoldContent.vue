<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import axios from 'axios'

import { authStore } from '@/stores/authStore'
import type { ShopItem } from '@/types/goldShop'
import { buyItem, type BuyResult } from '@/lib/goldShopContent'


const items = ref<ShopItem[]>([])

// 弹窗状态
const showModal = ref(false)
const modalType = ref<'success' | 'error'>('success')
const modalMessage = ref('')

function closeModal() {
  showModal.value = false
}

async function handleBuy(itemId: number, price: number) {
  const result: BuyResult = await buyItem(itemId, price)
  modalMessage.value = result.message
  modalType.value = result.success ? 'success' : 'error'
  showModal.value = true
}


onMounted(async () => {
  try {
    console.log('获取金币商店物品')
    const goldItems = await axios.get('/api/bag/gold/shop/get')
    console.log(goldItems.data)
    items.value = goldItems.data
  } catch (error) {
    console.log(error)
  }
})

const message = ref('')
const countdown = ref({ hour: '00', min: '00', sec: '00' })
let timer: ReturnType<typeof setInterval> | null = null
// 活动结束时间（固定写死，或从接口获取）
const END_TIME = new Date('2026-08-30 23:59:59').getTime()

let remainingSeconds = 0

// 从服务器获取时间
async function syncServerTime() {
  const start = Date.now()
  const { data } = await axios.get('/api/system/time')
  const end = Date.now()
  console.log(data)
  
  // 校正网络延迟
  const serverTime = data + (end - start) / 2
  
  // 计算剩余秒数
  remainingSeconds = Math.floor((END_TIME - serverTime) / 1000)
  
  // 更新显示
  updateCountdown()
  
  // 开始每秒自减
  startTimer()
}

function updateCountdown() {
  if (remainingSeconds <= 0) {
    countdown.value = { hour: '00', min: '00', sec: '00' }
    return
  }
  const h = Math.floor(remainingSeconds / 3600)
  const m = Math.floor((remainingSeconds % 3600) / 60)
  const s = remainingSeconds % 60
  countdown.value = {
    hour: h < 10 ? '0' + h : String(h),
    min: m < 10 ? '0' + m : String(m),
    sec: s < 10 ? '0' + s : String(s),
  }
}

function startTimer() {
  if (timer) clearInterval(timer)
  timer = setInterval(() => {
    remainingSeconds--
    updateCountdown()
  }, 1000)
}

onMounted(() => {
  syncServerTime()
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

</script>

<template>
  <div class="seckill-page">
    <header class="seckill-header">
      <div class="container">
        <div class="header-content">
          <h1 class="header-title">
            <span class="title-icon">⚡</span>
            限时秒杀
          </h1>
          <div class="header-currency">
            <div class="currency-item">
              <span class="currency-icon">💰</span>
              <span class="currency-value">{{ authStore.gold }}</span>
            </div>
            <div class="currency-item">
              <span class="currency-icon">💎</span>
              <span class="currency-value">{{ authStore.gems }}</span>
            </div>
          </div>
        </div>
      </div>
    </header>

    <section class="seckill-banner">
      <div class="container">
        <div class="banner-content">
          <div class="banner-info">
            <h2 class="banner-title">今日限时秒杀</h2>
            <p class="banner-subtitle">限量好物，抢完即止</p>
          </div>
          <div class="banner-countdown">
            <span class="countdown-label">距本场结束：</span>
            <div class="countdown-box">
              <div class="count-item">{{ countdown.hour }}</div>
              <span class="count-separator">:</span>
              <div class="count-item">{{ countdown.min }}</div>
              <span class="count-separator">:</span>
              <div class="count-item">{{ countdown.sec }}</div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <main class="seckill-main">
      <div class="container">
        <div v-if="message" class="message">{{ message }}</div>

        <div class="products-grid">
          <div 
            v-for="item in items" 
            :key="item.itemId" 
            class="product-card"
          >
            <div class="product-image">
              <!-- <span class="product-icon">{{ item.icon }}</span> -->
                <img :src="`/static/items/${item.icon}`" class="product-icon" />
            </div>
            <div class="product-info">
              <span class="product-tag">限时秒杀</span>
              <h3 class="product-name">{{ item.name }}</h3>
              <p class="product-desc">{{ item.description }}</p>
              <div class="product-price">
                <span class="seckill-price">¥{{ item.price }}</span>
                <span class="original-price">¥{{ item.originalPrice }}</span>
              </div>
              <div class="product-footer">
                <span class="product-progress">已抢{{ Math.round(item.sold / item.total * 100) }}%</span>
                <button 
                  class="buy-btn" 
                  :disabled="authStore.gold < item.price"
                  @click="handleBuy(item.itemId, item.price)"
                >
                  立即抢购
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- <div class="load-more">
          <button class="load-btn">加载更多商品</button>
        </div> -->
      </div>
    </main>

    <!-- 弹窗组件 -->
    <div v-if="showModal" class="modal-overlay">
      <div class="modal-dialog" @click.stop>
        <div class="modal-header">
          <span class="modal-icon">{{ modalType === 'success' ? '✅' : '❌' }}</span>
          <span class="modal-title">{{ modalType === 'success' ? '购买成功' : '购买失败' }}</span>
          <button class="modal-close" @click="closeModal">✕</button>
        </div>
        <div class="modal-body">
          <p class="modal-message">{{ modalMessage }}</p>
        </div>
        <div class="modal-footer">
          <button class="modal-btn" @click="closeModal">确定</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.seckill-page {
  min-height: 100vh;
  background: #ffffff;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

.seckill-header {
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.06);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 0;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 20px;
  font-weight: bold;
  color: #ff3c38;
}

.title-icon {
  font-size: 24px;
}

.header-currency {
  display: flex;
  gap: 16px;
}

.currency-item {
  display: flex;
  align-items: center;
  gap: 4px;
  background: rgba(255, 60, 56, 0.1);
  padding: 6px 12px;
  border-radius: 20px;
}

.currency-icon {
  font-size: 16px;
}

.currency-value {
  font-size: 14px;
  font-weight: bold;
  color: #ff3c38;
}

.seckill-banner {
  background: linear-gradient(135deg, #ff4340, #ff7a45);
  padding: 24px 0;
}

.banner-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

@media (min-width: 768px) {
  .banner-content {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
  }
}

.banner-info {
  color: white;
}

.banner-title {
  font-size: 26px;
  font-weight: 600;
  margin: 0;
}

.banner-subtitle {
  font-size: 14px;
  opacity: 0.9;
  margin: 4px 0 0;
}

.banner-countdown {
  display: flex;
  align-items: center;
  gap: 8px;
  color: white;
}

.countdown-label {
  font-size: 14px;
}

.countdown-box {
  display: flex;
  align-items: center;
  gap: 4px;
}

.count-item {
  width: 42px;
  height: 46px;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: bold;
}

.count-separator {
  font-size: 20px;
  font-weight: bold;
}

.seckill-main {
  padding: 30px 0;
}

.message {
  text-align: center;
  padding: 12px;
  margin-bottom: 20px;
  border-radius: 8px;
  background: rgba(255, 60, 56, 0.1);
  color: #ff3c38;
  font-size: 14px;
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

.product-card {
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
  transition: all 0.3s ease;
}

.product-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.12);
}

.product-image {
  width: 100%;
  height: 180px;
  background: linear-gradient(135deg, #f5f5f5 0%, #eeeeee 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.product-icon {
  width: 100%;
  height: 100%;
  object-fit: fill;  /* 拉伸填满，可能变形 */
}

.product-card:hover .product-icon {
  transform: scale(1.1);
}

.product-info {
  padding: 16px;
}

.product-tag {
  display: inline-block;
  padding: 2px 8px;
  background: rgba(255, 60, 56, 0.1);
  color: #ff3c38;
  font-size: 12px;
  border-radius: 4px;
  margin-bottom: 8px;
}

.product-name {
  font-size: 16px;
  font-weight: 500;
  margin: 0 0 4px;
  color: #121212;
}

.product-desc {
  font-size: 13px;
  color: #999;
  margin: 0 0 12px;
}

.product-price {
  display: flex;
  align-items: baseline;
  gap: 8px;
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

.buy-btn {
  padding: 8px 20px;
  background: linear-gradient(135deg, #ff4340, #ff7a45);
  border: none;
  border-radius: 20px;
  color: white;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
}

.buy-btn:hover:not(:disabled) {
  opacity: 0.9;
  transform: scale(1.05);
}

.buy-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
}

/* .load-more {
  text-align: center;
  margin-top: 30px;
}

.load-btn {
  padding: 12px 40px;
  border: 1px solid #ddd;
  border-radius: 30px;
  background: white;
  color: #666;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.load-btn:hover {
  border-color: #ff3c38;
  color: #ff3c38;
} */

/* 弹窗样式 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
}

.modal-dialog {
  background: white;
  border-radius: 12px;
  width: 320px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
  overflow: hidden;
}

.modal-header {
  display: flex;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #f0f0f0;
  position: relative;
}

.modal-icon {
  font-size: 24px;
  margin-right: 10px;
}

.modal-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.modal-close {
  position: absolute;
  right: 16px;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  font-size: 18px;
  color: #999;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
}

.modal-close:hover {
  background: #f5f5f5;
  color: #666;
}

.modal-body {
  padding: 24px 20px;
  text-align: center;
}

.modal-message {
  font-size: 15px;
  color: #666;
  margin: 0;
}

.modal-footer {
  padding: 12px 20px 20px;
  text-align: center;
}

.modal-btn {
  padding: 8px 32px;
  background: linear-gradient(135deg, #ff4340, #ff7a45);
  border: none;
  border-radius: 20px;
  color: white;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
}

.modal-btn:hover {
  opacity: 0.9;
  transform: scale(1.05);
}
</style>