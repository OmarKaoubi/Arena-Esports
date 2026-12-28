import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { config } from '../../core/config';
import { LiveStream, Match, Rating, Stats, Tournament } from '../../core/models';
import { Player } from '../../shared/player';
import { StatusBadge } from '../../shared/status-badge';

const COLORS: Record<string, string> = { LIVE: '#ff3d71', FINISHED: '#19e68c', SCHEDULED: '#7c5cff', CANCELLED: '#ffb020' };
const NAMES: Record<string, string> = { LIVE: 'En direct', FINISHED: 'Terminés', SCHEDULED: 'Planifiés', CANCELLED: 'Annulés' };

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, StatusBadge, Player],
  template: `
    <div class="page">
      <section class="hero">
        <div>
          <span class="tag">● Saison 2026</span>
          <h1>Bienvenue, <span class="grad-text">{{ firstName() }}</span></h1>
          <p>Suis les tournois en direct, gère les matchs et regarde l'ELO des joueurs évoluer en temps réel.</p>
          <div class="row" style="margin-top:18px">
            <a class="btn" routerLink="/tournaments">Voir les tournois</a>
            <a class="btn ghost" routerLink="/leaderboard">Classement ELO</a>
          </div>
        </div>
        <svg class="art" viewBox="0 0 200 200" aria-hidden="true">
          <defs><linearGradient id="hg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#7c5cff"/><stop offset="1" stop-color="#22d3ee"/></linearGradient></defs>
          <circle cx="100" cy="100" r="86" fill="none" stroke="url(#hg)" stroke-width="2" opacity=".5"/>
          <circle cx="100" cy="100" r="60" fill="none" stroke="url(#hg)" stroke-width="2" opacity=".35"/>
          <path d="M100 40 150 150h-22l-9-22H81l-9 22H50z M88 108h24l-12-32z" fill="url(#hg)"/>
        </svg>
      </section>

      @if (stats(); as s) {
        <div class="grid cols-4 kpis">
          <div class="card kpi"><div class="ic v">🏆</div><div><b>{{ s.tournaments }}</b><span>Tournois</span></div></div>
          <div class="card kpi"><div class="ic c">⚔️</div><div><b>{{ s.matches }}</b><span>Matchs joués ou prévus</span></div></div>
          <div class="card kpi"><div class="ic g">👥</div><div><b>{{ s.players }}</b><span>Joueurs inscrits</span></div></div>
          <div class="card kpi"><div class="ic p">🔴</div><div><b>{{ s.matchesByStatus['LIVE'] }}</b><span>Matchs en direct</span></div></div>
        </div>

        <div class="grid dash">
          <div class="card">
            <h3>Répartition des matchs</h3>
            <div class="donut-wrap">
              <svg viewBox="0 0 120 120" class="donut">
                <circle cx="60" cy="60" r="44" fill="none" stroke="rgba(255,255,255,.06)" stroke-width="16"/>
                @for (seg of segments(); track seg.key) {
                  <circle cx="60" cy="60" r="44" fill="none" [attr.stroke]="seg.color" stroke-width="16" stroke-linecap="butt"
                          [attr.stroke-dasharray]="seg.dash" [attr.stroke-dashoffset]="seg.offset" transform="rotate(-90 60 60)"/>
                }
                <text x="60" y="58" text-anchor="middle" class="big">{{ s.matches }}</text>
                <text x="60" y="73" text-anchor="middle" class="sub">matchs</text>
              </svg>
              <ul class="legend">
                @for (seg of segments(); track seg.key) {
                  <li><i [style.background]="seg.color"></i>{{ seg.name }}<b>{{ seg.value }}</b></li>
                }
              </ul>
            </div>
          </div>

          <div class="card">
            <div class="row spread"><h3>🔴 En direct</h3><a class="muted small" routerLink="/matches">Tout voir →</a></div>
            <div class="list">
              @for (m of live(); track m.id) {
                <a class="item" [routerLink]="m.tournamentId ? ['/tournaments', m.tournamentId] : ['/matches']">
                  <app-player [id]="m.firstPlayerId" [name]="m.firstPlayerName" [size]="30" /><span class="vs">VS</span><app-player [id]="m.secondPlayerId" [name]="m.secondPlayerName" [size]="30" />
                  <app-status class="end" status="LIVE" />
                </a>
              } @empty { <p class="muted">Aucun match en direct pour le moment.</p> }
            </div>
          </div>

          <div class="card">
            <div class="row spread"><h3>🏅 Top ELO</h3><a class="muted small" routerLink="/leaderboard">Classement →</a></div>
            <div class="list">
              @for (r of top(); track r.playerId; let i = $index) {
                <div class="item">
                  <span class="rk r{{ i + 1 }}">{{ i + 1 }}</span><app-player [id]="r.playerId" [name]="r.playerName" [size]="30" [link]="true" />
                  <b class="end elo">{{ r.elo }}</b>
                </div>
              } @empty { <p class="muted">Pas encore de classement.</p> }
            </div>
          </div>
        </div>

        @if (streams().length) {
          <div class="row spread" style="margin:30px 0 14px"><h2>📺 Joueurs en direct</h2><a class="muted" [href]="sites.stream">Arena Live →</a></div>
          <div class="grid cols-4">
            @for (s of streams(); track s.id) {
              <a class="card hover" [href]="sites.stream + '/streams/' + s.id">
                <div class="row spread"><app-player [id]="s.streamerId" [name]="s.streamerName" [size]="28" /><span class="muted small">👁 {{ s.viewerCount }}</span></div>
                <h3 style="margin-top:12px">{{ s.title }}</h3>
                <p class="muted small" style="margin:4px 0 0">{{ s.gameName }}</p>
              </a>
            }
          </div>
        }

        @if (mine().length) {
          <div class="row spread" style="margin:30px 0 14px"><h2>Mes prochains matchs</h2><a class="muted" [routerLink]="['/players', auth.playerId()]">Mon historique →</a></div>
          <div class="grid cols-4">
            @for (m of mine(); track m.id) {
              <a class="card hover mm" [routerLink]="['/tournaments', m.tournamentId]">
                <div class="row spread"><app-status [status]="m.status" /><span class="muted small">Round {{ m.round ?? '—' }}</span></div>
                <div class="vsline"><app-player [id]="m.firstPlayerId" [name]="m.firstPlayerName" [size]="28" /><span class="vs">VS</span><app-player [id]="m.secondPlayerId" [name]="m.secondPlayerName" [size]="28" /></div>
              </a>
            }
          </div>
        }

        <div class="row spread" style="margin:34px 0 14px"><h2>Tournois récents</h2><a class="muted" routerLink="/tournaments">Tous les tournois →</a></div>
        <div class="grid cols-4">
          @for (t of tournaments(); track t.id) {
            <a class="card hover" [routerLink]="['/tournaments', t.id]">
              <div class="row spread"><app-status [status]="t.status" /><span class="muted small">Jeu #{{ t.gameId }}</span></div>
              <h3 style="margin-top:12px">{{ t.name }}</h3>
              <p class="muted small" style="margin:4px 0 0">{{ t.maxParticipants ? t.maxParticipants + ' joueurs max' : 'Places illimitées' }}</p>
            </a>
          } @empty { <div class="empty" style="grid-column:1/-1"><div class="big">🏆</div>Aucun tournoi pour l'instant.</div> }
        </div>
      } @else {
        <div class="grid cols-4"><div class="skeleton" style="height:96px"></div><div class="skeleton" style="height:96px"></div><div class="skeleton" style="height:96px"></div><div class="skeleton" style="height:96px"></div></div>
      }
    </div>
  `,
  styles: [`
    .hero { display: flex; justify-content: space-between; align-items: center; gap: 20px; padding: 34px 38px; margin-bottom: 22px; border-radius: 22px; overflow: hidden; position: relative;
            background: linear-gradient(120deg, rgba(124,92,255,.28), rgba(34,211,238,.10) 60%, transparent), var(--bg2); border: 1px solid rgba(124,92,255,.35); box-shadow: 0 20px 60px rgba(124,92,255,.18); }
    .hero h1 { font-size: 44px; margin: 8px 0 6px; } .hero p { max-width: 520px; color: #b6bbd9; margin: 0; }
    .tag { font-size: 12px; font-weight: 700; letter-spacing: 1.2px; text-transform: uppercase; color: var(--cyan); }
    .art { width: 190px; height: 190px; flex: none; filter: drop-shadow(0 0 26px rgba(124,92,255,.55)); animation: float 6s ease-in-out infinite; }
    @keyframes float { 50% { transform: translateY(-10px) rotate(3deg); } }
    @media (max-width: 700px) { .art { display: none; } .hero h1 { font-size: 32px; } .hero { padding: 24px; } }
    .kpis { margin-bottom: 18px; }
    .kpi { display: flex; align-items: center; gap: 16px; padding: 18px 20px; }
    .kpi b { font: 700 34px var(--font-display); display: block; line-height: 1; } .kpi span { color: var(--muted); font-size: 13px; }
    .ic { width: 52px; height: 52px; border-radius: 15px; display: grid; place-items: center; font-size: 24px; flex: none; }
    .ic.v { background: rgba(124,92,255,.2); } .ic.c { background: rgba(34,211,238,.18); } .ic.g { background: rgba(25,230,140,.16); } .ic.p { background: rgba(255,61,113,.18); }
    .donut-wrap { display: flex; align-items: center; gap: 22px; margin-top: 14px; flex-wrap: wrap; }
    .donut { width: 168px; height: 168px; flex: none; } .donut circle { transition: stroke-dasharray .8s ease; }
    .donut .big { fill: var(--text); font: 700 22px var(--font-display); } .donut .sub { fill: var(--muted); font-size: 8px; }
    .legend { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 10px; flex: 1; min-width: 140px; }
    .legend li { display: flex; align-items: center; gap: 10px; color: #c8cce6; } .legend i { width: 10px; height: 10px; border-radius: 3px; } .legend b { margin-left: auto; }
    .list { display: flex; flex-direction: column; gap: 8px; margin-top: 14px; }
    .item { white-space: nowrap; display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 12px; background: var(--surface); border: 1px solid transparent; transition: border-color .15s; }
    a.item:hover { border-color: rgba(124,92,255,.5); } .end { margin-left: auto; } .vs { color: var(--muted); font-size: 11px; font-weight: 800; }
    .rk { width: 26px; height: 26px; border-radius: 8px; display: grid; place-items: center; font: 700 14px var(--font-display); background: var(--surface-2); }
    .r1 { background: linear-gradient(135deg, #ffd54a, #ff9f1a); color: #3a2600; } .r2 { background: linear-gradient(135deg, #e6ebf5, #aab4c8); color: #26303f; } .r3 { background: linear-gradient(135deg, #e8a36e, #b9692f); color: #2e1706; }
    .elo { font: 700 20px var(--font-display); color: var(--cyan); }
    .mm { display: flex; flex-direction: column; gap: 12px; } .vsline { display: flex; flex-direction: column; gap: 6px; }
  `],
})
export class Dashboard {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);

  readonly stats = signal<Stats | null>(null);
  readonly live = signal<Match[]>([]);
  /** Directs du microservice Stream. */
  readonly streams = signal<LiveStream[]>([]);
  readonly sites = config.sites;
  readonly top = signal<Rating[]>([]);
  readonly mine = signal<Match[]>([]);
  readonly tournaments = signal<Tournament[]>([]);

  readonly firstName = computed(() => (this.auth.user()?.name ?? '').split(' ')[0] || 'champion');

  readonly segments = computed(() => {
    const s = this.stats();
    if (!s) return [];
    const total = Math.max(s.matches, 1);
    const circ = 2 * Math.PI * 44;
    let acc = 0;
    return Object.keys(COLORS).map(key => {
      const value = s.matchesByStatus[key] ?? 0;
      const len = (value / total) * circ;
      const seg = { key, name: NAMES[key], color: COLORS[key], value, dash: `${len} ${circ - len}`, offset: -acc };
      acc += len;
      return seg;
    });
  });

  constructor() {
    this.api.liveStreamsWithNames(4).subscribe(s => this.streams.set(s));
    forkJoin({
      stats: this.api.stats(),
      live: this.api.matches({ status: 'LIVE', size: 5 }),
      tournaments: this.api.tournaments({ size: 4 }),
    }).subscribe(r => {
      this.stats.set(r.stats);
      this.live.set(r.live.content);
      this.tournaments.set(r.tournaments.content);
      // jeu du tournoi le plus récent qui a déjà des matchs joués
      const played = r.tournaments.content.find(t => t.status === 'IN_PROGRESS' || t.status === 'FINISHED');
      const gameId = (played ?? r.tournaments.content[0])?.gameId ?? 1;
      this.api.leaderboard(gameId, 5).subscribe(t => this.top.set(t));
      // mes matchs en direct ou à venir
      const me = this.auth.playerId();
      if (me) {   // un visiteur n'a pas de matchs
        forkJoin([this.api.matches({ playerId: me, status: 'LIVE', size: 4 }), this.api.matches({ playerId: me, status: 'SCHEDULED', size: 4 })])
          .subscribe(([live, next]) => this.mine.set([...live.content, ...next.content].slice(0, 4)));
      }
    });
  }
}
