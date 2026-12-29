import { Component, computed, inject, signal } from '@angular/core';
import { ApiService, errorText } from '../api.service';
import { AuthService } from '../auth.service';
import { StoreItem, TYPES } from '../models';
import { Picture } from '../picture';

@Component({
  selector: 'app-store',
  imports: [Picture],
  template: `
    <h2>🎮 Boutique</h2>
    <p class="hint">Les coins se gagnent en remportant des matchs. Un objet équipé est visible sur ton profil.</p>
    @if (message(); as m) { <p [class]="m.ok ? 'msg' : 'error'" role="status">{{ m.text }}</p> }
    <div class="filters">
      <button [class.secondary]="type()" (click)="type.set('')">Tout</button>
      @for (t of typeNames; track t) {
        <button [class.secondary]="type() !== t" (click)="type.set(t)">{{ types[t].label }}</button>
      }
    </div>
    <div class="grid">
      @for (item of shown(); track item.id) {
        <div class="card item">
          <app-picture [item]="item" />
          <span class="badge">{{ types[item.type].label }}</span>
          <h3>{{ item.name }}</h3>
          <p>{{ item.description }}</p>
          <p class="price">{{ item.price }} coins</p>
          @if (!auth.isLoggedIn()) {
            <button (click)="auth.login()">Se connecter pour acheter</button>
          } @else if (owned().has(item.id!)) {
            <button disabled>✓ Déjà à toi</button>
          } @else {
            <button (click)="buy(item)" [disabled]="!item.available || busy()">{{ item.available ? 'Acheter' : 'Indisponible' }}</button>
          }
        </div>
      } @empty { <p class="hint">{{ loading() ? 'Chargement…' : 'Aucun objet ici pour le moment.' }}</p> }
    </div>
  `
})
export class StorePage {
  private api = inject(ApiService);
  auth = inject(AuthService);
  types = TYPES;
  typeNames = Object.keys(TYPES);
  items = signal<StoreItem[]>([]);
  owned = signal<Set<number>>(new Set());
  type = signal('');
  shown = computed(() => this.items().filter(i => !this.type() || i.type === this.type()));
  message = signal<{ ok: boolean; text: string } | null>(null);
  loading = signal(true);
  busy = signal(false);

  constructor() {
    this.api.getItems().subscribe({
      next: d => { this.items.set(d); this.loading.set(false); },
      error: e => { this.loading.set(false); this.message.set({ ok: false, text: errorText(e) }); }
    });
    if (this.auth.isLoggedIn()) {
      this.api.getInventory(this.auth.playerId()).subscribe({
        next: d => this.owned.set(new Set(d.map(i => i.storeItem.id!))), error: () => undefined
      });
    }
  }

  buy(item: StoreItem) {
    this.busy.set(true);
    this.api.buy(this.auth.playerId(), item.id!).subscribe({
      next: () => {
        this.busy.set(false);
        this.owned.update(o => new Set([...o, item.id!]));
        this.message.set({ ok: true, text: `✅ ${item.name} acheté ! Équipe-le dans ton inventaire.` });
        this.api.getWallet(this.auth.playerId()).subscribe({ error: () => undefined });
      },
      error: e => { this.busy.set(false); this.message.set({ ok: false, text: '❌ ' + errorText(e) }); }
    });
  }
}
