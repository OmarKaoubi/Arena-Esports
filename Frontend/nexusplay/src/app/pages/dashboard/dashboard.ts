import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { config } from '../../core/config';
import { GamesService } from '../../core/games.service';
import { Article, LiveStream, Match, Rating, Stats, Tournament } from '../../core/models';
import { Art } from '../../shared/art';
import { ArticleCard } from '../../shared/article-card';
import { Player } from '../../shared/player';
import { StatusBadge } from '../../shared/status-badge';
import { TournamentCard } from '../../shared/tournament-card';

const COLORS: Record<string, string> = { LIVE: '#ff3d71', FINISHED: '#19e68c', SCHEDULED: '#7c5cff', CANCELLED: '#ffb020' };
const NAMES: Record<string, string> = { LIVE: 'En direct', FINISHED: 'Terminés', SCHEDULED: 'Planifiés', CANCELLED: 'Annulés' };

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, StatusBadge, Player, Art, ArticleCard, TournamentCard],
  template: `
    <div class="page">
      <section class="hero" [style.--accent]="heroGame()?.accent">
        @if (heroGame(); as g) { <img class="bg" [appArt]="g.backgroundUrl" [slug]="g.slug" alt=""> }
        <div>
          <h1>Bienvenue, {{ firstName() }}</h1>
          @if (featured(); as t) {
            <p><b>{{ t.name }}</b> · {{ heroGame()?.name }}<br>{{ t.status === 'OPEN' ? 'Les inscriptions sont ouvertes' : 'Le tournoi est en cours' }} : {{ t.participantCount }}{{ t.maxParticipants ? ' joueurs sur ' + t.maxParticipants : ' joueurs' }}.</p>
            <div class="row"><a class="btn" [routerLink]="['/tournaments', t.id]">{{ t.status === 'OPEN' ? 'Voir et s’inscrire' : 'Suivre le tournoi' }}</a><a class="btn ghost" routerLink="/games">Choisir un jeu</a></div>
          } @else {
            <p>Trouve ton jeu, inscris-toi à un tournoi et fais monter ton classement.</p>
            <div class="row"><a class="btn" routerLink="/games">Choisir un jeu</a><a class="btn ghost" routerLink="/tournaments">Voir les tournois</a></div>
          }
        </div>
      </section>

      @if (stats(); as s) {
        <div class="grid cols-4 kpis">
          <div class="card kpi"><svg class="ic v" viewBox="0 0 24 24" aria-hidden="true"><path d="M19 5h-2V3H7v2H3v3a5 5 0 0 0 4.400 5A5 5 0 0 0 11 15.900V19H8v2h8v-2h-3v-3.100A5 5 0 0 0 16.600 13 5 5 0 0 0 21 8V5z"/></svg><div><b>{{ s.tournaments }}</b><span>Tournois</span></div></div>
          <div class="card kpi"><svg class="ic c" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 4h5l11 11-3 3L6 7zM20 4h-5l-3 3 3 3 5-5zM4 15l3 3 3-3-3-3zM5 20l3-1-3-3-1 3z"/></svg><div><b>{{ s.matches }}</b><span>Matchs joués ou prévus</span></div></div>
          <div class="card kpi"><svg class="ic g" viewBox="0 0 24 24" aria-hidden="true"><path d="M9 11a4 4 0 1 0-4-4 4 4 0 0 0 4 4m8 0a3 3 0 1 0-3-3 3 3 0 0 0 3 3M9 13c-3 0-8 1.500-8 4.500V20h16v-2.500C17 14.500 12 13 9 13m8 0a9 9 0 0 1 2 4.500V20h4v-2.500c0-2.500-3.500-4.300-6-4.500"/></svg><div><b>{{ s.players }}</b><span>Joueurs inscrits</span></div></div>
          <div class="card kpi"><svg class="ic p" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8M5 5a10 10 0 0 0 0 14l1.500-1.500a8 8 0 0 1 0-11zm14 0-1.500 1.500a8 8 0 0 1 0 11L19 19a10 10 0 0 0 0-14"/></svg><div><b>{{ s.matchesByStatus['LIVE'] }}</b><span>Matchs en direct</span></div></div>
        </div>

        <div class="section-head"><h2>Jeux populaires</h2><a routerLink="/games">Tous les jeux</a></div>
        <div class="cover-grid six">
          @for (g of popular(); track g.id) {
            <a class="cover" [routerLink]="['/games', g.slug]" [style.--accent]="g.accent"><img [appArt]="g.coverUrl" [slug]="g.slug" [alt]="'Jaquette de ' + g.name"><div><b>{{ g.name }}</b><small>{{ g.tournaments }} tournoi{{ g.tournaments > 1 ? 's' : '' }}</small></div></a>
          }
        </div>

        <div class="grid dash" style="margin-top:30px">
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
            <div class="row spread"><h3>Matchs en direct</h3><a class="muted small" routerLink="/matches">Tout voir</a></div>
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
            <div class="row spread"><h3>Meilleurs ELO @if (topGame(); as g) { <span class="muted small">{{ g.name }}</span> }</h3><a class="muted small" routerLink="/leaderboard">Classement</a></div>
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
          <div class="row spread" style="margin:30px 0 14px"><h2>Joueurs en direct</h2><a class="muted" [href]="sites.stream">Arena Live</a></div>
          <div class="grid cols-4">
            @for (s of streams(); track s.id) {
              <a class="card hover" [href]="sites.stream + '/streams/' + s.id">
                <div class="row spread"><app-player [id]="s.streamerId" [name]="s.streamerName" [size]="28" /><span class="muted small">{{ s.viewerCount }} spectateur{{ s.viewerCount > 1 ? 's' : '' }}</span></div>
                <h3 style="margin-top:12px">{{ s.title }}</h3>
                <p class="muted small" style="margin:4px 0 0">{{ s.gameName }}</p>
              </a>
            }
          </div>
        }

        @if (mine().length) {
          <div class="row spread" style="margin:30px 0 14px"><h2>Mes prochains matchs</h2><a class="muted" [routerLink]="['/players', auth.playerId()]">Mon historique</a></div>
          <div class="grid cols-4">
            @for (m of mine(); track m.id) {
              <a class="card hover mm" [routerLink]="['/tournaments', m.tournamentId]">
                <div class="row spread"><app-status [status]="m.status" /><span class="muted small">Round {{ m.round ?? '—' }}</span></div>
                <div class="vsline"><app-player [id]="m.firstPlayerId" [name]="m.firstPlayerName" [size]="28" /><span class="vs">VS</span><app-player [id]="m.secondPlayerId" [name]="m.secondPlayerName" [size]="28" /></div>
              </a>
            }
          </div>
        }

        <div class="section-head"><h2>Tournois récents</h2><a routerLink="/tournaments">Tous les tournois</a></div>
        <div class="grid cols-3">
          @for (t of tournaments().slice(0, 3); track t.id) { <app-tournament-card [t]="t" /> }
          @empty { <div class="empty" style="grid-column:1/-1">Aucun tournoi pour l'instant.</div> }
        </div>

        @if (news().length) {
          <div class="section-head"><h2>Actualités esport</h2><a routerLink="/news">Tous les articles</a></div>
          <div class="grid cols-3">@for (a of news(); track a.id) { <app-article-card [a]="a" /> }</div>
        }
      } @else {
        <div class="grid cols-4"><div class="skeleton" style="height:96px"></div><div class="skeleton" style="height:96px"></div><div class="skeleton" style="height:96px"></div><div class="skeleton" style="height:96px"></div></div>
      }
    </div>
  `,
  styles: [`
    .hero { --accent: var(--violet); position: relative; isolation: isolate; overflow: hidden; display: flex; align-items: flex-end; min-height: 330px; padding: 34px 38px; margin-bottom: 20px; border-radius: 20px; border: 1px solid var(--line); background: var(--bg2); }
    .bg { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: 50% 22%; z-index: -2; } .hero::before { content: ''; position: absolute; inset: 0; z-index: -1; background: linear-gradient(90deg, rgba(8,10,20,.92), rgba(8,10,20,.45) 60%, transparent), linear-gradient(0deg, rgba(8,10,20,.6), transparent 60%); }
    .hero h1 { font-size: 46px; line-height: 1.05; } .hero p { font-size: 17px; color: #d5d8ef; margin: 10px 0 20px; } .hero .btn.ghost { background: rgba(8,10,20,.6); } .six { grid-template-columns: repeat(6, 1fr); }
    @media (max-width: 1100px) { .six { grid-template-columns: repeat(3, 1fr); } } @media (max-width: 700px) { .hero h1 { font-size: 32px; } .hero { padding: 22px; min-height: 280px; } .six { grid-template-columns: repeat(2, 1fr); } }
    .kpis { margin-bottom: 18px; }
    .kpi { display: flex; align-items: center; gap: 16px; padding: 18px 20px; }
    .kpi b { font: 700 34px var(--font-display); display: block; line-height: 1; } .kpi span { color: var(--muted); font-size: 13px; }
    .ic { width: 52px; height: 52px; border-radius: 15px; display: grid; place-items: center; padding: 13px; fill: currentColor; flex: none; }
    .ic.v { color: #a996ff; background: rgba(124,92,255,.2); } .ic.c { color: var(--cyan); background: rgba(34,211,238,.18); } .ic.g { color: var(--green); background: rgba(25,230,140,.16); } .ic.p { color: var(--pink); background: rgba(255,61,113,.18); }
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

  readonly news = signal<Article[]>([]);
  readonly games = inject(GamesService);
  /** À la une : un tournoi ouvert, sinon un tournoi en cours. */
  readonly featured = computed(() => this.tournaments().find(t => t.status === 'OPEN') ?? this.tournaments().find(t => t.status === 'IN_PROGRESS'));
  readonly heroGame = computed(() => this.games.get(this.featured()?.gameId) ?? this.games.all().at(0));
  readonly topGame = computed(() => this.games.get(this.top()[0]?.gameId));
  readonly popular = computed(() => [...this.games.active()].sort((a, b) => b.tournaments - a.tournaments || a.id - b.id).slice(0, 6));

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
    this.api.articles({ kind: 'NEWS', size: 3 }).subscribe({ next: p => this.news.set(p.content), error: () => undefined });
    this.api.liveStreamsWithNames(4).subscribe(s => this.streams.set(s));
    forkJoin({
      stats: this.api.stats(),
      live: this.api.matches({ status: 'LIVE', size: 5 }),
      tournaments: this.api.tournaments({ size: 12 }),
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
