import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { Match, MatchStatus } from '../../core/models';
import { Pagination } from '../../shared/pagination';
import { GameTag } from '../../shared/game-tag';
import { Player } from '../../shared/player';
import { StatusBadge } from '../../shared/status-badge';

@Component({
  selector: 'app-matches',
  imports: [RouterLink, StatusBadge, Pagination, Player, GameTag],
  template: `
    <div class="page">
      <div class="page-head"><div><h1>Matchs</h1><p>Tous les matchs de la plateforme, du plus récent au plus ancien.</p></div></div>
      <div class="chips" style="margin-bottom:20px">
        @for (f of filters; track f.value) { <button class="chip" [class.on]="status() === f.value" (click)="setStatus(f.value)">{{ f.label }}</button> }
        @if (auth.isLoggedIn()) { <button class="chip" [class.on]="onlyMine()" (click)="toggleMine()">👤 Mes matchs</button> }
      </div>

      <div class="card" style="padding:6px 8px">
        <table>
          <thead><tr><th>Jeu</th><th>Joueur 1</th><th style="text-align:center">Score</th><th>Joueur 2</th><th>Tour</th><th>Tournoi</th><th>Statut</th></tr></thead>
          <tbody>
            @for (m of items(); track m.id) {
              <tr>
                <td><app-game [id]="m.gameId" /></td>
                <td><app-player [id]="m.firstPlayerId" [name]="m.firstPlayerName" [size]="28" [link]="true" /> @if (m.winnerId === m.firstPlayerId) { <span class="crown">👑</span> }</td>
                <td class="score">{{ m.firstPlayerScore ?? '–' }} <span class="muted">:</span> {{ m.secondPlayerScore ?? '–' }}</td>
                <td><app-player [id]="m.secondPlayerId" [name]="m.secondPlayerName" [size]="28" [link]="true" /> @if (m.winnerId === m.secondPlayerId) { <span class="crown">👑</span> }</td>
                <td>{{ m.round ? 'R' + m.round : '—' }}</td>
                <td>@if (m.tournamentId) { <a class="lnk" [routerLink]="['/tournaments', m.tournamentId]">{{ m.tournamentName }}</a> } @else { <span class="muted">Match libre</span> }</td>
                <td><app-status [status]="m.status" /></td>
              </tr>
            } @empty {
              <tr><td colspan="7"><div class="empty" style="border:0">@if (loading()) { Chargement… } @else { <div class="big">⚔️</div>Aucun match. }</div></td></tr>
            }
          </tbody>
        </table>
      </div>
      <app-pagination [page]="page()" [totalPages]="totalPages()" [total]="total()" (go)="goTo($event)" />
    </div>
  `,
  styles: [`.score { text-align: center; font: 700 22px var(--font-display); white-space: nowrap; } .crown { font-size: 14px; } .lnk { color: var(--cyan); font-weight: 600; } .lnk:hover { text-decoration: underline; }`],
})
export class Matches {
  private readonly api = inject(ApiService);
  readonly filters: { value: MatchStatus | ''; label: string }[] = [
    { value: '', label: 'Tous' }, { value: 'LIVE', label: '🔴 En direct' }, { value: 'SCHEDULED', label: 'Planifiés' },
    { value: 'FINISHED', label: 'Terminés' }, { value: 'CANCELLED', label: 'Annulés' },
  ];
  readonly items = signal<Match[]>([]);
  readonly loading = signal(true);
  readonly status = signal<MatchStatus | ''>('');
  readonly onlyMine = signal(false);
  readonly auth = inject(AuthService);
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly total = signal(0);

  constructor() { this.load(); }

  load() {
    this.loading.set(true);
    this.api.matches({ status: this.status(), playerId: this.onlyMine() ? this.auth.playerId() : null, page: this.page(), size: 12 }).subscribe({
      next: p => { this.items.set(p.content); this.totalPages.set(p.totalPages); this.total.set(p.totalElements); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }
  toggleMine() { this.onlyMine.update(v => !v); this.page.set(0); this.load(); }
  setStatus(s: MatchStatus | '') { this.status.set(s); this.page.set(0); this.load(); }
  goTo(p: number) { this.page.set(p); this.load(); }
}
