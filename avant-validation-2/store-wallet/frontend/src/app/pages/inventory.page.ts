import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ApiService, errorText } from '../api.service';
import { AuthService } from '../auth.service';
import { PLATFORM } from '../config';
import { InventoryItem, TYPES } from '../models';
import { Picture } from '../picture';

@Component({
  selector: 'app-inventory',
  imports: [DatePipe, Picture],
  template: `
    <h2>🎒 Mon inventaire</h2>
    <p class="hint">Un seul objet équipé par type.
      @if (sites) { Tes objets équipés sont visibles sur <a [href]="sites.tournaments + '/players/' + auth.playerId()">ton profil</a>. }</p>
    @if (message(); as m) { <p [class]="m.ok ? 'msg' : 'error'" role="status">{{ m.text }}</p> }
    <div class="grid">
      @for (inv of items(); track inv.id) {
        <div class="card item" [class.on]="inv.equipped">
          <app-picture [item]="inv.storeItem" />
          <span class="badge">{{ types[inv.storeItem.type].label }}</span>
          <h3>{{ inv.storeItem.name }}</h3>
          <p>Payé : {{ inv.pricePaid }} coins</p>
          <p class="hint">Le {{ inv.purchaseDate | date:'dd/MM/yyyy HH:mm' }}</p>
          <button [class.secondary]="inv.equipped" [disabled]="busy()" (click)="equip(inv)">{{ inv.equipped ? 'Retirer' : 'Équiper' }}</button>
          <button class="danger" [disabled]="busy()" (click)="refund(inv)">Rembourser</button>
        </div>
      } @empty { <p class="hint">{{ loading() ? 'Chargement…' : "Aucun objet pour l'instant." }}</p> }
    </div>
  `
})
export class InventoryPage {
  private api = inject(ApiService);
  auth = inject(AuthService);
  sites = PLATFORM;
  types = TYPES;
  items = signal<InventoryItem[]>([]);
  message = signal<{ ok: boolean; text: string } | null>(null);
  loading = signal(true);
  busy = signal(false);

  constructor() { this.load(); }

  private load() {
    this.api.getInventory(this.auth.playerId()).subscribe({
      next: d => { this.items.set(d); this.loading.set(false); },
      error: e => { this.loading.set(false); this.fail(e); }
    });
  }
  private fail = (e: Parameters<typeof errorText>[0]) => {
    this.busy.set(false);
    this.message.set({ ok: false, text: '❌ ' + errorText(e) });
  };

  equip(inv: InventoryItem) {
    this.busy.set(true);
    this.api.equip(inv.id, !inv.equipped).subscribe({
      next: () => { this.busy.set(false); this.message.set(null); this.load(); }, error: this.fail
    });
  }

  refund(inv: InventoryItem) {
    if (!confirm(`Rendre « ${inv.storeItem.name} » et récupérer ${inv.pricePaid} coins ?`)) return;
    this.busy.set(true);
    this.api.refund(inv.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.message.set({ ok: true, text: `✅ ${inv.pricePaid} coins rendus` });
        this.load();
        this.api.getWallet(this.auth.playerId()).subscribe({ error: () => undefined });
      },
      error: this.fail
    });
  }
}
