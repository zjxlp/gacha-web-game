<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import axios from 'axios'
import { authStore } from '@/stores/authStore'
import type { ShopItem } from '@/types/goldShop'
import GoldProductCard from './gold/GoldProductCard.vue'
import GoldSearchResult from './gold/GoldSearchResult.vue'
import GoldProductDetail from './gold/GoldProductDetail.vue'

type Page = 'list' | 'search' | 'detail'

const currentPage = ref<Page>('list')
const items = ref<ShopItem[]>([])
const searchInput = ref('')

// 搜索结果
const searchKeyword = ref('')
const searchResults = ref<ShopItem[]>([])

// 详情页当前商品
const currentItem = ref<ShopItem | null>(null)

// ============ 倒计时 ============
const countdown = ref({ hour: '00', min: '00', sec: '00' })
let timer: ReturnType<typeof setInterval> | null = null
const END_TIME = new Date('2026-08-30 23:59:59').getTime()
let remainingSeconds = 0

async function syncServerTime() {
  const start = Date.now()
  const { data } = await axios.get('/api/system/time')
  const end = Date.now()
  const serverTime = data + (end - start) / 2
  remainingSeconds = Math.floor((END_TIME - serverTime) / 1000)
  updateCountdown()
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

// ============ 商品 ============
onMounted(async () => {
  try {
    const goldItems = await axios.get('/api/bag/gold/shop/get')
    items.value = goldItems.data
  } catch {
  }
  syncServerTime()
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

// ============ 搜索 ============
function doSearch() {
  const kw = searchInput.value.trim()
  if (!kw) return
  searchKeyword.value = kw
  searchResults.value = items.value.filter(
    (it) =>
      it.name.toLowerCase().includes(kw.toLowerCase()) ||
      it.description.toLowerCase().includes(kw.toLowerCase())
  )
  currentPage.value = 'search'
}

function goList() {
  currentPage.value = 'list'
}

// ============ 详情 ============
function openItemDetail(item: ShopItem) {
  currentItem.value = item
  currentPage.value = 'detail'
}

// 从详情页返回
function backFromDetail() {
  currentItem.value = null
  currentPage.value = 'list'
}
</script>

<template>
  <div class="seckill-page">
    <!-- ================= 页面：商品列表 ================= -->
    <template v-if="currentPage === 'list'">
      <header class="seckill-header">
        <div class="container">
          <div class="header-content">
            <h1 class="header-title">
              <span class="title-icon">⚡</span>
              限时秒杀
            </h1>

            <!-- 搜索栏 -->
            <div class="search-bar">
              <input
                v-model="searchInput"
                class="search-input"
                type="text"
                placeholder="搜索商品，按回车搜索"
                @keyup.enter="doSearch"
              />
              <button class="search-btn" @click="doSearch">🔍</button>
            </div>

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
          <div class="products-grid">
            <GoldProductCard
              v-for="item in items"
              :key="item.itemId"
              :item="item"
              @click="openItemDetail(item)"
            />
          </div>
        </div>
      </main>
    </template>

    <!-- ================= 页面：搜索结果 ================= -->
    <GoldSearchResult
      v-else-if="currentPage === 'search'"
      :keyword="searchKeyword"
      :results="searchResults"
      @back="goList"
      @open-item="openItemDetail"
    />

    <!-- ================= 页面：商品详情 ================= -->
    <GoldProductDetail
      v-else-if="currentPage === 'detail' && currentItem"
      :item="currentItem"
      @back="backFromDetail"
      @bought="backFromDetail"
    />
  </div>
</template>

<style scoped>
.seckill-page {
  min-height: 100vh;
  background: #ffffff;
  width: 100%;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

/* ====== Header + 搜索栏 ====== */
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
  gap: 16px;
  padding: 16px 0;
  flex-wrap: wrap;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 20px;
  font-weight: bold;
  color: #ff3c38;
  margin: 0;
  flex-shrink: 0;
}

.title-icon {
  font-size: 24px;
}

.search-bar {
  flex: 1;
  max-width: 520px;
  display: flex;
  align-items: center;
  background: #f5f5f5;
  border-radius: 24px;
  padding: 4px 4px 4px 16px;
  transition: all 0.2s;
  border: 2px solid transparent;
}

.search-bar:focus-within {
  background: #fff;
  border-color: #ff3c38;
}

.search-input {
  flex: 1;
  height: 36px;
  background: transparent;
  border: none;
  outline: none;
  font-size: 14px;
  color: #333;
}

.search-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: none;
  background: linear-gradient(135deg, #ff4340, #ff7a45);
  color: white;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.search-btn:hover {
  opacity: 0.9;
  transform: scale(1.05);
}

.header-currency {
  display: flex;
  gap: 16px;
  flex-shrink: 0;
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

/* ====== Banner ====== */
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

/* ====== 商品列表 ====== */
.seckill-main {
  padding: 30px 0;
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
