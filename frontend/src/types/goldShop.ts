export interface ShopItem {
  itemId: number
  name: string
  icon: string
  price: number
  originalPrice: number
  description: string
  sold: number
  total: number     //总数量
}

export interface ShopItemBuyRequest {
  // token: string | null
  itemId: number
  price: number
  uuid: string  // 交易ID
}