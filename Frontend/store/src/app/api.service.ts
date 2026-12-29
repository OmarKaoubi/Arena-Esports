import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { catchError, map, of, tap } from 'rxjs';
import { API_URL, PLATFORM } from './config';
import { Game, InventoryItem, Player, StoreItem, Transaction, Wallet } from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  /** Catalogue des jeux de NexusPlay. Vide quand la boutique tourne seule. */
  readonly games = signal<Game[]>([]);
  loadGames() {
    if (PLATFORM && !this.games().length) this.http.get<Game[]>(`${API_URL}/api/games`).subscribe({ next: g => this.games.set(g), error: () => undefined });
  }
  gameName(id: number | null | undefined) { return this.games().find(g => g.id === id)?.name ?? ''; }

  /** Solde affiché dans le menu, relu après chaque achat ou remboursement. */
  readonly balance = signal<number | null>(null);

  getItems() { return this.http.get<StoreItem[]>(`${API_URL}/api/store/items`); }
  createItem(i: StoreItem) { return this.http.post<StoreItem>(`${API_URL}/api/store/items`, i); }
  updateItem(id: number, i: StoreItem) { return this.http.put<StoreItem>(`${API_URL}/api/store/items/${id}`, i); }
  saveImage(id: number, image: Blob) {
    return this.http.put<StoreItem>(`${API_URL}/api/store/items/${id}/image`, image, { headers: { 'Content-Type': image.type } });
  }
  deleteImage(id: number) { return this.http.delete<StoreItem>(`${API_URL}/api/store/items/${id}/image`); }
  deleteItem(id: number) { return this.http.delete(`${API_URL}/api/store/items/${id}`); }

  buy(playerId: string, storeItemId: number) {
    return this.http.post<InventoryItem>(`${API_URL}/api/inventory/purchase`, { playerId, storeItemId });
  }
  getInventory(playerId: string) {
    return this.http.get<InventoryItem[]>(`${API_URL}/api/inventory/player/${encodeURIComponent(playerId)}`);
  }
  equip(id: number, on: boolean) {
    return this.http.put<InventoryItem>(`${API_URL}/api/inventory/${id}/${on ? 'equip' : 'unequip'}`, {});
  }
  refund(id: number) { return this.http.delete(`${API_URL}/api/inventory/${id}/refund`); }

  getWallet(playerId: string) {
    return this.http.get<Wallet>(`${API_URL}/api/wallets/player/${encodeURIComponent(playerId)}`)
      .pipe(tap(w => this.balance.set(w.balance)));
  }
  getMyTransactions(playerId: string) {
    return this.http.get<Transaction[]>(`${API_URL}/api/wallets/player/${encodeURIComponent(playerId)}/transactions`);
  }

  // ----- ADMIN -----
  credit(playerId: string, amount: number) {
    return this.http.post<Wallet>(`${API_URL}/api/wallets/admin/credit`, {}, { params: { playerId, amount } });
  }
  getTransactions() { return this.http.get<Transaction[]>(`${API_URL}/api/wallets/admin/transactions`); }
  getAllWallets() { return this.http.get<Wallet[]>(`${API_URL}/api/wallets/admin/wallets`); }

  // ----- Match & Tournoi : noms des joueurs (facultatif, absent quand la boutique tourne seule) -----
  searchPlayers(q: string) {
    if (!PLATFORM || !q.trim()) return of<Player[]>([]);
    return this.http.get<{ content: Player[] }>(`${API_URL}/api/players`, { params: { q: q.trim(), size: 6 } })
      .pipe(map(p => p.content), catchError(() => of<Player[]>([])));
  }
  player(id: string) {
    if (!PLATFORM) return of(null);
    return this.http.get<Player>(`${API_URL}/api/players/${encodeURIComponent(id)}`).pipe(catchError(() => of(null)));
  }
}

/** Message lisible : celui du service s'il y en a un. */
export function errorText(e: HttpErrorResponse): string {
  if (e.status === 0) return 'Le serveur ne répond pas';
  if (e.status === 503) return 'Boutique momentanément indisponible, réessaie dans quelques secondes';
  return e.error?.message || `Erreur ${e.status}`;
}
