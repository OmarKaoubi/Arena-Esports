import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { InventoryItem, StoreItem, Wallet } from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  getItems() { return this.http.get<StoreItem[]>('/api/store/items'); }
  createItem(i: StoreItem) { return this.http.post<StoreItem>('/api/store/items', i); }
  updateItem(id: number, i: StoreItem) { return this.http.put<StoreItem>(`/api/store/items/${id}`, i); }
  deleteItem(id: number) { return this.http.delete(`/api/store/items/${id}`); }

  buy(playerId: number, storeItemId: number) {
    return this.http.post<InventoryItem>('/api/inventory/purchase', { playerId, storeItemId });
  }
  getInventory(playerId: number) {
    return this.http.get<InventoryItem[]>(`/api/inventory/player/${playerId}`);
  }
  getWallet(playerId: number) {
    return this.http.get<Wallet>(`/api/wallets/player/${playerId}`);
  }
  credit(playerId: number, amount: number) {
    return this.http.post(`/api/wallets/admin/credit?playerId=${playerId}&amount=${amount}`, {});
  }
  getTransactions() {
    return this.http.get<any[]>('/api/wallets/admin/transactions');
  }
  getAllWallets() {
    return this.http.get<any[]>('/api/wallets/admin/wallets');
  }
}
