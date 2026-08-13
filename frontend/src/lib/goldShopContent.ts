import axios from 'axios'
import type { ShopItemBuyRequest } from '@/types/goldShop'

export interface BuyResult {
  success?: boolean
  defeat?: boolean
  message: string
}

function generateUUID(): string {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, c => {
    const r = Math.random() * 16 | 0
    const v = c === 'x' ? r : (r & 0x3 | 0x8)
    return v.toString(16)
  })
}

export async function buyItem(itemId: number, price: number): Promise<BuyResult> {
  try {
    const request: ShopItemBuyRequest = {
      itemId: Number(itemId),
      price: Number(price),
      // uuid: crypto.randomUUID()   http环境不支持crypto.randomUUID
      uuid: generateUUID()
    }
    const response = await axios.post('/api/bag/gold/shop/buy', {
      itemId: request.itemId,
      price: request.price,
      uuid: request.uuid
    })
    return {
      success: response.data.success,
      defeat: response.data.defeat,
      message: response.data.message
    }
  } catch (error: any) {
    let message = '购买失败！'
    if (error.response?.data?.message) {
      message = error.response.data.message
    }
    return { defeat: true, message }
  }
}