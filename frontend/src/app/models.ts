export interface StoreItem {
  id?: number;
  name: string;
  description: string;
  type: string;
  price: number;
  available: boolean;
}

export interface InventoryItem {
  id: number;
  playerId: number;
  storeItem: StoreItem;
  pricePaid: number;
  purchaseDate: string;
  equipped: boolean;
}

export interface Wallet {
  id: number;
  playerId: number;
  balance: number;
}
