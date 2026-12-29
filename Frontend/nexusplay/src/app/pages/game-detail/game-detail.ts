import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { GamesService } from '../../core/games.service';
import { Article, Game, GameItem, GameItemKind, Rating, Tournament } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { Art } from '../../shared/art';
import { ArticleCard } from '../../shared/article-card';
import { Player } from '../../shared/player';
import { Rank } from '../../shared/rank';
import { TournamentCard } from '../../shared/tournament-card';

const KINDS: { kind: GameItemKind; label: string }[] = [
  { kind: 'CHARACTER', label: 'Personnages' }, { kind: 'SKIN', label: 'Skins et cosmétiques' }, { kind: 'VEHICLE', label: 'Véhicules' },
  { kind: 'MAP', label: 'Cartes' }, { kind: 'MODE', label: 'Modes de jeu' }, { kind: 'TEAM', label: 'Équipes professionnelles' },
];

@Component({
  selector: 'app-game-detail',
  imports: [RouterLink, Art, ArticleCard, Player, Rank, TournamentCard],
  template: `
    @if (game(); as g) {
      <div [style.--accent]="g.accent">
        <header class="hero">
          <img class="bg" [appArt]="g.backgroundUrl" [slug]="g.slug" alt="">
          <div class="in">
            <img class="cov" [appArt]="g.coverUrl" [slug]="g.slug" [alt]="'Jaquette de ' + g.name">
            <div>
              @if (g.logoUrl && !logoMissing()) { <h1><img class="logo" [src]="g.logoUrl" [alt]="g.name" (error)="logoMissing.set(true)"></h1> } @else { <h1>{{ g.name }}</h1> }
              @if (g.slug === 'fortnite') { <p class="nm">{{ g.name }}</p> }
              <p class="tagline">{{ g.tagline }}</p>
              <div class="row">@for (c of g.categories; track c) { <span class="pill">{{ c }}</span> }</div>
              <div class="row cta">
                <a class="btn" routerLink="/tournaments" [queryParams]="{ jeu: g.id }">Voir les tournois</a>
                <a class="btn ghost" routerLink="/leaderboard" [queryParams]="{ jeu: g.id }">Classement</a>
                @if (g.officialUrl) { <a class="btn ghost" [href]="g.officialUrl" target="_blank" rel="noopener noreferrer">Site officiel ↗</a> }
                @if (auth.isAdmin()) { <button class="btn ghost" (click)="toggle(g)">{{ g.active ? 'Retirer du catalogue' : 'Remettre au catalogue' }}</button> }
              </div>
            </div>
          </div>
        </header>

        <div class="page">
          <div class="about">
            <section>
              <h2>Le jeu</h2>
              <p>{{ g.description }}</p>
              <dl>
                <div><dt>Éditeur</dt><dd>{{ g.publisher }}</dd></div>
                <div><dt>Développeur</dt><dd>{{ g.developer }}</dd></div>
                <div><dt>Première sortie</dt><dd>{{ g.releaseYear }}</dd></div>
                <div><dt>Format</dt><dd>{{ g.teamFormat }}</dd></div>
              </dl>
            </section>
            <section class="card">
              <h3>Meilleurs joueurs</h3>
              @for (r of top(); track r.playerId; let i = $index) {
                <div class="rk"><b>{{ i + 1 }}</b><app-player [id]="r.playerId" [name]="r.playerName" [size]="30" [link]="true" /><app-rank [elo]="r.elo" /><span>{{ r.elo }}</span></div>
              } @empty { <p class="muted">Le classement démarre avec le premier match terminé.</p> }
            </section>
          </div>

          @if (tournaments().length) {
            <div class="section-head"><h2>Tournois</h2><a routerLink="/tournaments" [queryParams]="{ jeu: g.id }">Tous les tournois {{ g.name }}</a></div>
            <div class="grid cols-3">@for (t of tournaments(); track t.id) { <app-tournament-card [t]="t" /> }</div>
          }

          @if (kinds().length) {
            <div class="section-head"><h2>Dans le jeu</h2></div>
            <div class="chips" role="tablist">
              @for (k of kinds(); track k.kind) { <button class="chip" role="tab" [attr.aria-selected]="kind() === k.kind" [class.on]="kind() === k.kind" (click)="picked.set(k.kind)">{{ k.label }}</button> }
            </div>
            <div class="items" [class]="kind()">
              @for (i of shown(); track i.id) {
                <article class="it">
                  @if (i.imageUrl) { <div class="im"><img [appArt]="i.imageUrl" [slug]="g.slug" [alt]="i.name"></div> }
                  <div class="tx"><h3>{{ i.name }}</h3>@if (i.subtitle) { <span>{{ i.subtitle }}</span> }<p>{{ i.description }}</p></div>
                </article>
              }
            </div>
          }

          @if (articles().length) {
            <div class="section-head"><h2>Actualités et guides</h2><a routerLink="/news">Tous les articles</a></div>
            <div class="grid cols-3">@for (a of articles(); track a.id) { <app-article-card [a]="a" /> }</div>
          }
        </div>
      </div>
    } @else if (missing()) {
      <div class="page"><div class="empty"><h2>Jeu introuvable</h2><p>Il n'est pas dans le catalogue. <a routerLink="/games">Voir tous les jeux</a></p></div></div>
    } @else { <div class="skeleton" style="height:380px;border-radius:0"></div> }
  `,
  styles: [`
    .hero { position: relative; min-height: 400px; display: flex; align-items: flex-end; isolation: isolate; overflow: hidden; }
    .bg { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: 50% 25%; z-index: -2; }
    .hero::before { content: ''; position: absolute; inset: 0; z-index: -1; background: linear-gradient(180deg, rgba(8,10,20,.25), rgba(8,10,20,.72) 55%, var(--bg)), linear-gradient(90deg, rgba(8,10,20,.75), transparent 70%); }
    .in { display: flex; gap: 28px; align-items: flex-end; width: 100%; max-width: 1400px; margin: 0 auto; padding: 90px 34px 10px; }
    .cov { width: 190px; aspect-ratio: 3/4; object-fit: cover; border-radius: 14px; flex: none; box-shadow: 0 20px 50px rgba(0,0,0,.6), 0 0 0 1px color-mix(in srgb, var(--accent) 60%, transparent); }
    h1 { font-size: 52px; line-height: 1; text-transform: uppercase; letter-spacing: 1px; } .logo { height: 86px; max-width: min(360px, 60vw); object-fit: contain; object-position: left; display: block; }
    .nm { font: 700 30px var(--font-display); margin: 6px 0 0; } .tagline { font-size: 18px; margin: 12px 0; } .cta { margin-top: 18px; } .hero .btn:not(.ghost) { background: var(--accent); color: #0b0d18; box-shadow: none; } .hero .ghost { background: rgba(8,10,20,.6); }
    .about { display: grid; grid-template-columns: 1.5fr 1fr; gap: 34px; } .about p { color: #c8cce6; max-width: 68ch; } h2 { font-size: 26px; }
    dl { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 16px; margin: 20px 0 0; } dt { color: var(--muted); font-size: 12px; } dd { margin: 2px 0 0; font-weight: 600; }
    .rk { display: flex; align-items: center; gap: 10px; padding: 9px 0; border-bottom: 1px solid var(--line); } .rk:last-child { border: 0; } .rk > b { width: 18px; color: var(--muted); font: 700 18px var(--font-display); } app-rank { margin-left: auto; } .rk > span { font: 700 20px var(--font-display); width: 46px; text-align: right; }
    .items { display: grid; gap: 14px; margin-top: 16px; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); }
    .it { border: 1px solid var(--line); border-radius: 14px; overflow: hidden; background: var(--bg2); transition: border-color .2s; } .it:hover { border-color: var(--accent); }
    .im { height: 150px; background: radial-gradient(circle at 50% 40%, color-mix(in srgb, var(--accent) 34%, transparent), transparent 75%); } .im img { width: 100%; height: 100%; object-fit: cover; object-position: 50% 15%; display: block; }
    .SKIN .im img { object-fit: contain; padding: 10px; } .tx { padding: 14px 16px 16px; } .tx span { font-size: 12px; font-weight: 600; color: color-mix(in srgb, var(--accent) 65%, white); } .tx p { margin: 6px 0 0; font-size: 13px; color: #aeb3d2; }
    @media (max-width: 800px) { .about { grid-template-columns: 1fr; } .cov { display: none; } .in { padding: 90px 16px 0; } h1 { font-size: 38px; } .items { grid-template-columns: repeat(2, 1fr); } .im { height: 120px; } }
  `],
})
export class GameDetail {
  readonly slug = input.required<string>();
  private readonly api = inject(ApiService);
  private readonly catalogue = inject(GamesService);
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  readonly game = signal<Game | null>(null);
  readonly missing = signal(false);
  readonly logoMissing = signal(false);
  readonly items = signal<GameItem[]>([]);
  readonly top = signal<Rating[]>([]);
  readonly tournaments = signal<Tournament[]>([]);
  readonly articles = signal<Article[]>([]);
  readonly kinds = computed(() => KINDS.filter(k => this.items().some(i => i.kind === k.kind)));
  readonly picked = signal<GameItemKind | null>(null);
  readonly kind = computed(() => this.kinds().find(k => k.kind === this.picked())?.kind ?? this.kinds()[0]?.kind ?? null);
  readonly shown = computed(() => this.items().filter(i => i.kind === this.kind()));

  constructor() {
    effect(() => {
      const slug = this.slug();
      this.game.set(null); this.missing.set(false); this.logoMissing.set(false); this.picked.set(null);
      this.api.game(slug).subscribe({
        next: g => {
          if (this.slug() !== slug) return;
          this.game.set(g);
          this.api.gameItems(g.id).subscribe(i => this.items.set(i));
          this.api.leaderboard(g.id, 5).subscribe({ next: r => this.top.set(r), error: () => this.top.set([]) });
          this.api.tournaments({ gameId: g.id, size: 3 }).subscribe(p => this.tournaments.set(p.content));
          this.api.articles({ gameId: g.id, size: 3 }).subscribe(p => this.articles.set(p.content));
        },
        error: () => this.missing.set(true),
      });
    });
  }

  toggle(g: Game) {
    this.api.updateGame({ ...g, active: !g.active }).subscribe(u => {
      this.game.set(u);
      this.catalogue.reload();
      this.toast.ok(u.active ? `${u.name} accepte de nouveau des tournois` : `${u.name} n'accepte plus de nouveau tournoi`);
    });
  }
}
