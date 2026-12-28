import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subject, debounceTime } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { Player as PlayerModel } from '../../core/models';
import { Pagination } from '../../shared/pagination';
import { Player } from '../../shared/player';

@Component({
  selector: 'app-players',
  imports: [FormsModule, RouterLink, Pagination, Player],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h1>Joueurs</h1><p>Les membres de la communauté. Un compte = un joueur : inscris-toi sur la page de connexion pour apparaître ici.</p></div>
        <input class="search" placeholder="🔍 Rechercher un joueur…" [ngModel]="q()" (ngModelChange)="search$.next($event)">
      </div>

      @if (loading()) {
        <div class="grid cols-4">@for (i of [1,2,3,4]; track i) { <div class="skeleton" style="height:110px"></div> }</div>
      } @else {
        <div class="grid cols-4">
          @for (p of items(); track p.id) {
            <a class="card hover pc" [routerLink]="['/players', p.id]">
              <app-player [id]="p.id" [name]="p.displayName" [size]="56" [label]="false" />
              <div class="who"><b>{{ p.displayName }}</b><span class="muted small">&#64;{{ p.username }}</span>
                @if (p.id === auth.playerId()) { <span class="me">C'est toi</span> }</div>
            </a>
          } @empty { <div class="empty" style="grid-column:1/-1"><div class="big">👥</div>Aucun joueur trouvé.</div> }
        </div>
        <app-pagination [page]="page()" [totalPages]="totalPages()" [total]="total()" (go)="goTo($event)" />
      }
    </div>
  `,
  styles: [`
    .search { max-width: 300px; }
    .pc { display: flex; align-items: center; gap: 16px; padding: 18px; }
    .who { display: flex; flex-direction: column; gap: 2px; min-width: 0; } .who b { font-size: 16px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .me { width: fit-content; font-size: 10px; font-weight: 800; letter-spacing: .8px; text-transform: uppercase; color: var(--cyan); background: rgba(34,211,238,.14); padding: 2px 8px; border-radius: 6px; margin-top: 4px; }
  `],
})
export class Players {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  readonly items = signal<PlayerModel[]>([]);
  readonly loading = signal(true);
  readonly q = signal('');
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly total = signal(0);
  readonly search$ = new Subject<string>();

  constructor() {
    this.search$.pipe(debounceTime(300)).subscribe(v => { this.q.set(v); this.page.set(0); this.load(); });
    this.load();
  }

  load() {
    this.loading.set(true);
    this.api.players({ q: this.q(), page: this.page(), size: 12 }).subscribe({
      next: p => { this.items.set(p.content); this.totalPages.set(p.totalPages); this.total.set(p.totalElements); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }
  goTo(p: number) { this.page.set(p); this.load(); }
}
