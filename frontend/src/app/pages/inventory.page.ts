import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { InventoryItem } from '../models';

@Component({
  selector: 'app-inventory',
  standalone: true,
  imports: [DatePipe],
  template: `
    <h2>🎒 Mon inventaire</h2>
    @if (!auth.isLoggedIn()) {
      <p class="hint">Connecte-toi pour voir ton inventaire.</p>
    } @else {
      <p class="wallet">💰 Solde : <b>{{ balance() }}</b> coins</p>
      <div class="grid">
        @for (inv of items(); track inv.id) {
          <div class="card">
            <span class="badge">{{ inv.storeItem.type }}</span>
            <h3>{{ inv.storeItem.name }}</h3>
            <p>Payé : {{ inv.pricePaid }} coins</p>
            <p class="hint">Le {{ inv.purchaseDate | date:'dd/MM/yyyy HH:mm' }}</p>
          </div>
        } @empty {
          <p class="hint">Aucun objet pour l'instant.</p>
        }
      </div>
    }
  `
})
export class InventoryPage implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);
  items = signal<InventoryItem[]>([]);
  balance = signal<number | string>('...');

  ngOnInit() {
    if (!this.auth.isLoggedIn()) return;
    const id = this.auth.playerId();
    this.api.getInventory(id).subscribe(data => this.items.set(data));
    this.api.getWallet(id).subscribe({
      next: w => this.balance.set(w.balance),
      error: () => this.balance.set('pas de wallet')
    });
  }
}
