import axios from 'axios'
import type { ShopItemBuyRequest } from '@/types/goldShop'

export interface BuyResult {
  success?: boolean
  defeat?: boolean
  message: string
  /** 扣完金币后的最新余额（后端返回，用来实时刷新顶栏金币，不用换 JWT/重登） */
  gold_balance?: number
  /** 购买到的道具名（后端查 item_def 返回真实名称） */
  item_name?: string
  /** 真实 item_def.id（不是秒杀行 id） */
  item_def_id?: number
  /** 背包里这个道具的最新数量（购买后） */
  bag_quantity?: number
  /** 业务错误码（0=OK /1=不存在 /2=缓存异常 /3=库存不足 /5=金币不足） */
  code?: number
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
      success: !!response.data?.success,
      defeat: !!response.data?.defeat,
      message: response.data?.message ?? '购买失败（无响应）',
      code: response.data?.code,
      gold_balance: typeof response.data?.gold_balance === 'number'
        ? Number(response.data.gold_balance)
        : undefined,
      item_name: response.data?.item_name ?? undefined,
      item_def_id: typeof response.data?.item_def_id === 'number'
        ? Number(response.data.item_def_id)
        : undefined,
      bag_quantity: typeof response.data?.bag_quantity === 'number'
        ? Number(response.data.bag_quantity)
        : undefined,
    }
  } catch (error: any) {
    let message = '购买失败！'
    if (error.response?.data?.message) {
      message = error.response.data.message
    } else if (error?.message) {
      message = error.message
    }
    return { defeat: true, success: false, message }
  }
}