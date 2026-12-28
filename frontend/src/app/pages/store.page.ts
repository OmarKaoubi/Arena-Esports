import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { StoreItem } from '../models';

@Component({
  selector: 'app-store',
  standalone: true,
  template: `
    <h2>🎮 Boutique</h2>
    @if (message()) { <p class="msg">{{ message() }}</p> }
    <div class="grid">
      @for (item of items(); track item.id) {
        <div class="card">
          <span class="badge">{{ item.type }}</span>
          <h3>{{ item.name }}</h3>
          <p>{{ item.description }}</p>
          <p class="price">{{ item.price }} coins</p>
          @if (auth.isLoggedIn()) {
            <button (click)="buy(item)" [disabled]="!item.available">
              {{ item.available ? 'Acheter' : 'Indisponible' }}
            </button>
          } @else {
            <p class="hint">Connecte-toi pour acheter</p>
          }
        </div>
      }
    </div>
  `
})
export class StorePage implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);
  items = signal<StoreItem[]>([]);
  message = signal('');

  ngOnInit() {
    this.api.getItems().subscribe(data => this.items.set(data));
  }

  buy(item: StoreItem) {
    this.api.buy(this.auth.playerId(), item.id!).subscribe({
      next: () => this.message.set(`✅ ${item.name} acheté !`),
      error: e => this.message.set('❌ ' + (e.error?.message ?? 'Erreur'))
    });
  }
}
