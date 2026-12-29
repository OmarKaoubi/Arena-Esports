import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { ApiService } from '../../core/api.service';
import { Rating } from '../../core/models';
import { GamesService } from '../../core/games.service';
import { Art } from '../../shared/art';
import { Player } from '../../shared/player';
import { Rank } from '../../shared/rank';

@Component({
  selector: 'app-leaderboard',
  imports: [FormsModule, RouterLink, Art, Player, Rank],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h1>Classement <span class="grad-text">ELO</span></h1><p>Mis à jour automatiquement à la fin de chaque match (K = 32).</p></div>
        <label class="f pick">Jeu<select [ngModel]="gameId()" (ngModelChange)="setGame($event)">@for (g of games.all(); track g.id) { <option [ngValue]="g.id">{{ g.name }}</option> }</select></label>
      </div>
      @if (games.get(gameId()); as g) {
        <a class="gb" [routerLink]="['/games', g.slug]" [style.--accent]="g.accent"><img [appArt]="g.bannerUrl" [slug]="g.slug" alt=""><b>{{ g.name }}</b></a>
      }

      @if (ratings().length) {
        <div class="podium">
          @for (p of podium(); track p.r.playerId) {
            <div class="pod" [class]="'p' + p.rank">
              <span class="medal">{{ ['🥇','🥈','🥉'][p.rank - 1] }}</span>
              <app-player [id]="p.r.playerId" [name]="p.r.playerName" [size]="p.rank === 1 ? 84 : 64" [label]="false" />
              <a class="name" [routerLink]="['/players', p.r.playerId]">{{ p.r.playerName }}</a>
              <span class="elo">{{ p.r.elo }}</span>
              <span class="muted small">{{ p.r.wins }}V · {{ p.r.losses }}D</span>
              <div class="base"></div>
            </div>
          }
        </div>

        <div class="card" style="padding:6px 8px;margin-top:26px">
          <table>
            <thead><tr><th>#</th><th>Joueur</th><th>ELO</th><th>Palier</th><th style="width:20%"></th><th>V</th><th>D</th><th>Victoires</th><th>Matchs</th></tr></thead>
            <tbody>
              @for (r of ratings(); track r.playerId; let i = $index) {
                <tr [class.me]="r.playerId === auth.playerId()">
                  <td><span class="rk" [class]="'r' + (i + 1)">{{ i + 1 }}</span></td>
                  <td><app-player [id]="r.playerId" [name]="r.playerName" [size]="30" [link]="true" /></td>
                  <td class="elo-c">{{ r.elo }}</td>
                  <td><app-rank [elo]="r.elo" /></td>
                  <td><div class="bar"><i [style.width.%]="(r.elo / max()) * 100"></i></div></td>
                  <td style="color:var(--green);font-weight:700">{{ r.wins }}</td>
                  <td style="color:var(--pink);font-weight:700">{{ r.losses }}</td>
                  <td>{{ winRate(r) }}%</td>
                  <td class="muted">{{ r.matchesPlayed }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty"><div class="big">🏅</div>@if (loading()) { Chargement… } @else if (failed()) { Classement momentanément indisponible. Les tournois et les matchs continuent. } @else { Aucun joueur classé pour ce jeu : termine un match pour démarrer le classement. }</div>
      }
    </div>
  `,
  styles: [`
    .pick { width: 230px; } .gb { position: relative; display: flex; align-items: flex-end; height: 130px; padding: 14px 20px; border-radius: 16px; overflow: hidden; border: 1px solid var(--line); isolation: isolate; }
    .gb img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; z-index: -2; } .gb::before { content: ''; position: absolute; inset: 0; z-index: -1; background: linear-gradient(90deg, rgba(8,10,20,.85), transparent 70%); } .gb b { font: 700 30px var(--font-display); }
    .podium { display: flex; justify-content: center; align-items: flex-end; gap: 22px; margin-top: 10px; flex-wrap: wrap; }
    .pod { display: flex; flex-direction: column; align-items: center; gap: 6px; width: 200px; position: relative; padding-top: 8px; }
    .pod .base { width: 100%; border-radius: 14px 14px 0 0; margin-top: 8px; background: linear-gradient(180deg, rgba(124,92,255,.4), rgba(124,92,255,.05)); border: 1px solid var(--line); border-bottom: 0; }
    .p1 .base { height: 110px; background: linear-gradient(180deg, rgba(255,213,74,.45), rgba(255,159,26,.04)); } .p2 .base { height: 76px; } .p3 .base { height: 52px; }
    .p1 { order: 2; } .p2 { order: 1; } .p3 { order: 3; }
    .p1 app-player { filter: drop-shadow(0 0 22px rgba(255,213,74,.6)); }
    .medal { font-size: 30px; } .name { font: 700 18px var(--font-display); } .elo { font: 700 32px var(--font-display); color: var(--cyan); line-height: 1; }
    .rk { width: 28px; height: 28px; border-radius: 9px; display: inline-grid; place-items: center; font: 700 14px var(--font-display); background: var(--surface-2); }
    .r1 { background: linear-gradient(135deg, #ffd54a, #ff9f1a); color: #3a2600; } .r2 { background: linear-gradient(135deg, #e6ebf5, #aab4c8); color: #26303f; } .r3 { background: linear-gradient(135deg, #e8a36e, #b9692f); color: #2e1706; }
    tr.me { background: rgba(34,211,238,.08); }
    .elo-c { font: 700 22px var(--font-display); color: var(--cyan); }
  `],
})
export class Leaderboard {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  readonly games = inject(GamesService);
  readonly gameId = signal(Number(inject(ActivatedRoute).snapshot.queryParamMap.get('jeu')) || 1);
  readonly ratings = signal<Rating[]>([]);
  readonly loading = signal(true);
  /** Le service de classement n'a pas répondu : à ne pas confondre avec « personne n'est classé ». */
  readonly failed = signal(false);
  readonly max = computed(() => Math.max(...this.ratings().map(r => r.elo), 1));
  readonly podium = computed(() => this.ratings().slice(0, 3).map((r, i) => ({ r, rank: i + 1 })));

  constructor() { this.load(); }

  winRate(r: Rating) { return r.matchesPlayed ? Math.round((r.wins / r.matchesPlayed) * 100) : 0; }
  setGame(v: number) { if (v > 0) { this.gameId.set(v); this.load(); } }
  load() {
    this.loading.set(true); this.failed.set(false);
    this.api.leaderboard(this.gameId(), 50).subscribe({
      next: r => { this.ratings.set(r); this.loading.set(false); },
      error: () => { this.ratings.set([]); this.failed.set(true); this.loading.set(false); },
    });
  }
}
