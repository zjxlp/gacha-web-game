<script setup lang="ts">
import { ref, computed } from 'vue'
import type { ShopItem } from '@/types/goldShop'
import { authStore } from '@/stores/authStore'
import { buyItem, type BuyResult } from '@/lib/goldShopContent'

const props = defineProps<{
  item: ShopItem
}>()

const emit = defineEmits<{
  (e: 'back'): void
  (e: 'bought'): void
}>()

// 弹窗状态
const showModal = ref(false)
const modalType = ref<'success' | 'error'>('success')
const modalMessage = ref('')

function closeModal() {
  showModal.value = false
  if (modalType.value === 'success') {
    emit('bought')
  }
}

async function handleBuy() {
  const result: BuyResult = await buyItem(props.item.itemId, props.item.price)
  modalMessage.value = result.message
  modalType.value = result.success ? 'success' : 'error'
  showModal.value = true

  // 购买响应返回后：实时刷新顶栏金币（后端原子扣 auth_db.app_user.gold，并回传新余额）
  // MainView + BagView 顶栏都读 authStore.gold，赋值后整个应用的金币立刻变（响应式），不用换 JWT / 重登
  // 注意：不仅成功时同步，金币不足 / 背包写入失败 也会带 gold_balance（当前真余额），也要同步
  if (typeof result.gold_balance === 'number') {
    authStore.gold = result.gold_balance
  }
  // 顺便：宝石商城未来扩展，扣钻石接口回传 gem_balance 也同步
  const anyResult = result as any
  if (typeof anyResult?.gem_balance === 'number') {
    authStore.gems = anyResult.gem_balance
  }
  // 兜底：如果后端接口没回 gold_balance（旧版本/异常），就强制调 refreshAsset 拉一次最新余额
  if (typeof result.gold_balance !== 'number') {
    import('@/stores/authStore').then(m => m.refreshAsset()).catch(() => {})
  }
}

const soldPercent = computed(() => {
  return props.item.total > 0 ? Math.round(props.item.sold / props.item.total * 100) : 0
})

// ================= 评论区 =================
interface Comment {
  id: number
  username: string
  content: string
  time: string
  avatarColor: string
}

const comments = ref<Comment[]>([
  {
    id: 1,
    username: '玩家1023',
    content: '质量不错，收到货完好，性价比很高！',
    time: '2026-08-12 14:25',
    avatarColor: '#ff7a45',
  },
  {
    id: 2,
    username: '神秘商人',
    content: '朋友推荐来的，确实好用，下次还会回购。',
    time: '2026-08-10 09:03',
    avatarColor: '#646cff',
  },
  {
    id: 3,
    username: '路过的小白',
    content: '秒杀抢到的，价格真的很香！',
    time: '2026-08-08 21:52',
    avatarColor: '#18b26e',
  },
])

const commentInput = ref('')

function submitComment() {
  const content = commentInput.value.trim()
  if (!content) return
  const uname = authStore.userId ? `玩家${authStore.userId}` : '我'
  const newComment: Comment = {
    id: Date.now(),
    username: uname,
    content,
    time: new Date().toLocaleString('zh-CN', { hour12: false }).replace(/\//g, '-'),
    avatarColor: '#ff3c38',
  }
  comments.value.unshift(newComment)
  commentInput.value = ''
}
</script>

<template>
  <div class="detail-page">
    <div class="page-top">
      <button class="back-btn" @click="emit('back')">← 返回</button>
      <h2 class="page-title">商品详情</h2>
    </div>

    <div class="detail-layout">
      <!-- 左侧图 -->
      <div class="image-wrap">
        <img :src="`/static/items/${props.item.icon}`" class="detail-image" />
      </div>

      <!-- 右侧信息 -->
      <div class="info-wrap">
        <span class="product-tag">限时秒杀</span>
        <h1 class="product-name">{{ props.item.name }}</h1>
        <p class="product-desc">{{ props.item.description }}</p>

        <div class="price-box">
          <span class="seckill-price">¥{{ props.item.price }}</span>
          <span class="original-price">¥{{ props.item.originalPrice }}</span>
          <span class="discount-tag">省{{ props.item.originalPrice - props.item.price }}元</span>
        </div>

        <div class="stock-row">
          <div class="stock-label">
            已售：{{ props.item.sold }} / {{ props.item.total }}
          </div>
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: soldPercent + '%' }" />
          </div>
          <div class="stock-text">已抢{{ soldPercent }}%</div>
        </div>

        <div class="action-row">
          <button
            class="buy-btn"
            :disabled="authStore.gold < props.item.price"
            @click="handleBuy"
          >
            立即购买
          </button>
          <div class="gold-hint">
            <span class="gold-icon">💰</span>
            我的金币：<strong>{{ authStore.gold }}</strong>
          </div>
        </div>
      </div>
    </div>

    <!-- 评论区（下滑看到） -->
    <section class="comment-section">
      <header class="comment-header">
        <h3>用户评论（{{ comments.length }}）</h3>
      </header>

      <div class="comment-input-box">
        <input
          v-model="commentInput"
          class="comment-input"
          type="text"
          placeholder="发表你的评论..."
          @keyup.enter="submitComment"
        />
        <button class="comment-submit" @click="submitComment">发布</button>
      </div>

      <div class="comment-list">
        <div v-for="c in comments" :key="c.id" class="comment-item">
          <div class="comment-avatar" :style="{ background: c.avatarColor }">
            {{ c.username.charAt(0) }}
          </div>
          <div class="comment-body">
            <div class="comment-meta">
              <span class="comment-user">{{ c.username }}</span>
              <span class="comment-time">{{ c.time }}</span>
            </div>
            <div class="comment-content">{{ c.content }}</div>
          </div>
        </div>
      </div>
    </section>

    <!-- 弹窗 -->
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
.detail-page {
  width: 100%;
  padding-bottom: 40px;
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

.detail-layout {
  display: grid;
  grid-template-columns: 1fr;
  gap: 24px;
  padding: 4px;
}

@media (min-width: 900px) {
  .detail-layout {
    grid-template-columns: 1fr 1fr;
    gap: 40px;
  }
}

.image-wrap {
  width: 100%;
  aspect-ratio: 1 / 1;
  background: linear-gradient(135deg, #f5f5f5 0%, #eeeeee 100%);
  border-radius: 12px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}

.detail-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info-wrap {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.product-tag {
  display: inline-block;
  padding: 3px 10px;
  background: rgba(255, 60, 56, 0.1);
  color: #ff3c38;
  font-size: 13px;
  border-radius: 4px;
  align-self: flex-start;
  font-weight: 500;
}

.product-name {
  font-size: 26px;
  font-weight: 600;
  color: #121212;
  margin: 0;
  line-height: 1.3;
}

.product-desc {
  font-size: 15px;
  color: #666;
  margin: 0;
  line-height: 1.6;
}

.price-box {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: linear-gradient(135deg, rgba(255, 67, 64, 0.08), rgba(255, 122, 69, 0.08));
  border-radius: 10px;
}

.seckill-price {
  font-size: 30px;
  font-weight: bold;
  color: #ff3c38;
}

.original-price {
  font-size: 15px;
  color: #bbb;
  text-decoration: line-through;
}

.discount-tag {
  margin-left: auto;
  padding: 4px 12px;
  background: #ff3c38;
  color: white;
  font-size: 12px;
  border-radius: 12px;
  font-weight: 500;
}

.stock-row {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px 0;
  border-top: 1px solid #f0f0f0;
  border-bottom: 1px solid #f0f0f0;
}

.stock-label {
  font-size: 14px;
  color: #555;
}

.progress-bar {
  width: 100%;
  height: 10px;
  background: #f0f0f0;
  border-radius: 6px;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #ff4340, #ff7a45);
  transition: width 0.3s;
  border-radius: 6px;
}

.stock-text {
  font-size: 13px;
  color: #ff3c38;
  font-weight: 500;
}

.action-row {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 4px;
  flex-wrap: wrap;
}

.buy-btn {
  padding: 14px 44px;
  background: linear-gradient(135deg, #ff4340, #ff7a45);
  border: none;
  border-radius: 30px;
  color: white;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 6px 18px rgba(255, 67, 64, 0.3);
}

.buy-btn:hover:not(:disabled) {
  opacity: 0.92;
  transform: translateY(-2px);
}

.buy-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
  box-shadow: none;
}

.gold-hint {
  font-size: 14px;
  color: #666;
  display: flex;
  align-items: center;
  gap: 4px;
}

.gold-hint strong {
  color: #ff3c38;
  font-size: 16px;
}

.gold-icon {
  font-size: 16px;
}

/* ========= 评论区 ========= */
.comment-section {
  margin-top: 40px;
  padding-top: 28px;
  border-top: 1px solid #f0f0f0;
}

.comment-header h3 {
  font-size: 18px;
  font-weight: 600;
  color: #121212;
  margin: 0 0 20px;
}

.comment-input-box {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.comment-input {
  flex: 1;
  padding: 12px 16px;
  border: 1px solid #dee2e6;
  border-radius: 8px;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}

.comment-input:focus {
  border-color: #ff3c38;
}

.comment-submit {
  padding: 10px 24px;
  background: linear-gradient(135deg, #ff4340, #ff7a45);
  border: none;
  border-radius: 8px;
  color: white;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.comment-submit:hover {
  opacity: 0.9;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.comment-item {
  display: flex;
  gap: 12px;
  padding: 12px;
  border-radius: 10px;
  background: #fafafa;
}

.comment-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 600;
  flex-shrink: 0;
}

.comment-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.comment-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}

.comment-user {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.comment-time {
  font-size: 12px;
  color: #999;
}

.comment-content {
  font-size: 14px;
  color: #444;
  line-height: 1.5;
  word-break: break-word;
}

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
