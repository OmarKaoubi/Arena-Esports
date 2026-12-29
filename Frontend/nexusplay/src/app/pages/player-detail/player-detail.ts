import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { AvatarService, toAvatarBlob } from '../../core/avatar.service';
import { config } from '../../core/config';
import { EquippedItem, LiveStream, Match, PlayerProfile, ProfileForm } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { GamesService } from '../../core/games.service';
import { Art } from '../../shared/art';
import { GameTag } from '../../shared/game-tag';
import { Modal } from '../../shared/modal';
import { Rank } from '../../shared/rank';
import { Pagination } from '../../shared/pagination';
import { Player } from '../../shared/player';
import { StatusBadge } from '../../shared/status-badge';

@Component({
  selector: 'app-player-detail',
  imports: [RouterLink, DatePipe, FormsModule, Pagination, Player, StatusBadge, Modal, Art, GameTag, Rank],
  template: `
    <div class="page">
      <a class="muted small" routerLink="/players">← Tous les joueurs</a>

      @if (profile(); as p) {
        <div class="card head" [style.--accent]="mainGame()?.accent">
          <img class="bg" [appArt]="mainGame()?.backgroundUrl" [slug]="mainGame()?.slug" alt="">
          <app-player [id]="p.id" [name]="p.displayName" [size]="92" [label]="false" />
          <div>
            <h1>{{ p.displayName }} @if (p.id === auth.playerId()) { <span class="me">C'est toi</span> }</h1>
            <p class="muted" style="margin:4px 0 0">&#64;{{ p.username }} · membre depuis le {{ p.memberSince | date: 'd MMMM y' }}</p>
            @if (p.bio) { <p class="bio">{{ p.bio }}</p> }
            @if (equipped().length) {
              <div class="row gear" aria-label="Objets équipés">
                @for (i of equipped(); track i.id) { <span [title]="i.description">@if (picture(i); as src) { <img [src]="src" alt=""> }{{ i.name }}</span> }
              </div>
            }
            <div class="row" style="margin-top:10px">
              @if (live(); as s) { <a class="btn sm" [href]="sites.stream + '/streams/' + s.id">🔴 En direct : {{ s.title }}</a> }
              <a class="btn ghost sm" [href]="sites.training + '/?player=' + p.id">🎯 Smart Training</a>
              @if (offers()) { <a class="btn ghost sm" [href]="sites.coaching + '/?coach=' + p.id">🎓 Coach : {{ offers() }} offre{{ offers() > 1 ? 's' : '' }}</a> }
            </div>
            @if (p.id === auth.playerId()) {
              <div class="row" style="margin-top:10px">
                <button class="btn ghost sm" (click)="openEdit(p)">✏️ Modifier mon profil</button>
                <button class="btn ghost sm" (click)="auth.changePassword()">🔑 Changer mon mot de passe</button>
                <a class="btn ghost sm" [href]="sites.store + '/inventory'">🎒 Mon inventaire</a>
              </div>
            }
          </div>
          <div class="stats">
            <div><b>{{ p.tournamentsJoined }}</b><span>tournois</span></div>
            <div><b>{{ totalMatches() }}</b><span>matchs</span></div>
            <div><b>{{ bestElo(p) }}</b><span>meilleur ELO</span></div>
          </div>
        </div>

        <h2 style="margin:28px 0 14px">Classement par jeu</h2>
        <div class="grid cols-4">
          @for (r of p.ratings; track r.gameId) {
            <div class="card rt" [style.--accent]="games.get(r.gameId)?.accent">
              <app-game [id]="r.gameId" />
              <div class="row spread"><b class="elo">{{ r.elo }}</b><app-rank [elo]="r.elo" /></div>
              <div class="bar"><i [style.width.%]="winRate(r)"></i></div>
              <span class="small"><span style="color:var(--green)">{{ r.wins }} V</span> · <span style="color:var(--pink)">{{ r.losses }} D</span> · {{ winRate(r) }}% de victoires</span>
            </div>
          } @empty { <div class="empty" style="grid-column:1/-1"><div class="big">🏅</div>{{ hasFinished() ? 'ELO momentanément indisponible.' : 'Pas encore de match classé.' }}</div> }
        </div>

        <h2 style="margin:28px 0 14px">Historique des matchs</h2>
        <div class="card" style="padding:6px 8px">
          <table>
            <thead><tr><th>Jeu</th><th>Adversaire</th><th style="text-align:center">Score</th><th>Résultat</th><th>Tournoi</th><th>Statut</th></tr></thead>
            <tbody>
              @for (m of matches(); track m.id) {
                <tr>
                  <td><app-game [id]="m.gameId" /></td>
                  <td><app-player [id]="opp(m, p.id).id" [name]="opp(m, p.id).name" [size]="28" [link]="true" /></td>
                  <td class="sc">{{ mine(m, p.id) }} <span class="muted">:</span> {{ theirs(m, p.id) }}</td>
                  <td>@if (m.status === 'FINISHED') { <span [class]="m.winnerId === p.id ? 'w' : 'l'">{{ m.winnerId === p.id ? 'Victoire' : 'Défaite' }}</span> } @else { <span class="muted">—</span> }</td>
                  <td>@if (m.tournamentId) { <a class="lnk" [routerLink]="['/tournaments', m.tournamentId]">{{ m.tournamentName }}</a> } @else { <span class="muted">Libre</span> }</td>
                  <td><app-status [status]="m.status" /></td>
                </tr>
              } @empty { <tr><td colspan="6"><div class="empty" style="border:0">Aucun match joué.</div></td></tr> }
            </tbody>
          </table>
        </div>
        <app-pagination [page]="page()" [totalPages]="totalPages()" [total]="totalMatches()" (go)="goTo($event)" />
      } @else if (missing()) {
        <div class="empty" style="margin-top:14px"><div class="big">🔍</div>Ce joueur n'existe pas ou a été supprimé.</div>
      } @else {
        <div class="skeleton" style="height:150px;margin-top:14px"></div>
      }

      @if (editing()) {
        <app-modal title="Modifier mon profil" (closed)="editing.set(false)">
          <form class="form-grid" (ngSubmit)="save()" #f="ngForm">
            <div class="full picker">
              <div class="cur">
                <app-player [id]="p0().id" [name]="form.displayName || p0().displayName" [size]="72" [label]="false" />
                <div class="acts">
                  <b>Ma photo</b>
                  <span class="muted small">Choisis une image ci-dessous ou envoie la tienne (PNG, JPEG, WebP).</span>
                  <div class="row">
                    <button type="button" class="btn ghost sm" [disabled]="busy()" (click)="file.click()">📷 Téléverser une image</button>
                    @if (hasChoice()) { <button type="button" class="btn ghost sm" [disabled]="busy()" (click)="resetAvatar()">↺ Par défaut</button> }
                    <input #file type="file" accept="image/png,image/jpeg,image/webp" hidden (change)="onFile($event)">
                  </div>
                </div>
              </div>
              <div class="gallery" role="listbox" aria-label="Galerie d'avatars">
                @for (k of presets; track k) {
                  <button type="button" class="pick" [class.on]="current() === k" [disabled]="busy()" (click)="choose(k)" [attr.aria-label]="'Avatar ' + k">
                    <img [src]="'/avatars/' + k + '.svg'" alt="" loading="lazy">
                  </button>
                }
              </div>
            </div>
            <label class="f full">Nom affiché
              <input name="displayName" [(ngModel)]="form.displayName" required minlength="2" maxlength="50" placeholder="Ton pseudo">
            </label>
            <label class="f full">Présentation
              <textarea name="bio" rows="4" maxlength="500" [(ngModel)]="form.bio" placeholder="Quelques mots sur toi, tes jeux préférés…"></textarea>
              <span class="muted small">{{ form.bio.length }}/500</span>
            </label>
            <div class="full row" style="justify-content:flex-end">
              <button type="button" class="btn ghost" (click)="editing.set(false)">Annuler</button>
              <button class="btn" [disabled]="f.invalid || saving()">Enregistrer</button>
            </div>
          </form>
        </app-modal>
      }
    </div>
  `,
  styles: [`
    .head { --accent: var(--violet); position: relative; overflow: hidden; isolation: isolate; padding: 30px 28px; display: flex; align-items: center; gap: 24px; margin-top: 14px; flex-wrap: wrap; }
    .head > .bg { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: 50% 20%; z-index: -2; } .head::before { content: ''; position: absolute; inset: 0; z-index: -1; background: linear-gradient(90deg, rgba(8,10,20,.94) 35%, rgba(8,10,20,.62)); }
    .picker { display: flex; flex-direction: column; gap: 14px; padding-bottom: 14px; border-bottom: 1px solid var(--line); }
    .cur { display: flex; align-items: center; gap: 16px; } .acts { display: flex; flex-direction: column; gap: 6px; }
    .row { display: flex; gap: 8px; flex-wrap: wrap; }
    .gallery { display: grid; grid-template-columns: repeat(auto-fill, minmax(52px, 1fr)); gap: 8px; max-height: 190px; overflow-y: auto; padding: 4px; }
    .pick { padding: 0; border: 2px solid transparent; border-radius: 50%; background: none; cursor: pointer; aspect-ratio: 1; overflow: hidden; transition: transform .15s, border-color .15s; }
    .pick img { width: 100%; height: 100%; display: block; border-radius: 50%; }
    .pick:hover:not(:disabled) { transform: scale(1.08); } .pick.on { border-color: var(--cyan); box-shadow: 0 0 0 3px rgba(34,211,238,.25); }
    .bio { margin: 10px 0 0; max-width: 520px; color: var(--text); white-space: pre-line; }
    .head h1 { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
    .me { font: 800 10px Inter, sans-serif; letter-spacing: .8px; text-transform: uppercase; color: var(--cyan); background: rgba(34,211,238,.14); padding: 3px 9px; border-radius: 6px; }
    .gear { margin-top: 10px; } .gear img { width: 26px; height: 26px; object-fit: contain; } .gear span { display: inline-flex; align-items: center; gap: 7px; font-size: 12px; font-weight: 600; padding: 4px 10px; border-radius: 8px; color: #facc15; background: rgba(250,204,21,.12); }
    .stats { display: flex; gap: 28px; margin-left: auto; } .stats div { display: flex; flex-direction: column; align-items: center; }
    .stats b { font: 700 32px var(--font-display); line-height: 1; } .stats span { font-size: 12px; color: var(--muted); }
    .rt { --accent: var(--violet); border-top: 3px solid var(--accent); display: flex; flex-direction: column; gap: 10px; } .elo { font: 700 44px var(--font-display); line-height: 1; color: var(--cyan); }
    .sc { font: 700 20px var(--font-display); white-space: nowrap; } .w { color: var(--green); font-weight: 700; } .l { color: var(--pink); font-weight: 700; }
    .lnk { color: var(--cyan); font-weight: 600; } .lnk:hover { text-decoration: underline; }
  `],
})
export class PlayerDetail {
  readonly id = input.required<string>();
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);

  private readonly toast = inject(ToastService);
  readonly editing = signal(false);
  readonly saving = signal(false);
  form: ProfileForm = { displayName: '', bio: '' };

  readonly profile = signal<PlayerProfile | null>(null);
  readonly missing = signal(false);
  /** Direct du joueur sur Arena Live, s'il y en a un. */
  readonly live = signal<LiveStream | null>(null);
  /** Nombre d'offres de coaching de ce joueur (0 : il n'est pas coach). */
  readonly offers = signal(0);
  /** Objets de la boutique équipés par ce joueur. */
  readonly equipped = signal<EquippedItem[]>([]);
  readonly games = inject(GamesService);
  /** Jeu le mieux classé : il habille le haut du profil. */
  readonly mainGame = computed(() => {
    const best = [...(this.profile()?.ratings ?? [])].sort((a, b) => b.elo - a.elo)[0];
    return this.games.get(best?.gameId);
  });
  /** Photo envoyée à la boutique, ou visuel du catalogue des jeux. */
  picture(i: EquippedItem) { return i.imageUrl?.startsWith('/api/') ? config.apiUrl.replace(/\/api$/, '') + i.imageUrl : i.imageUrl; }
  readonly sites = config.sites;
  readonly matches = signal<Match[]>([]);
  /** Des matchs terminés mais aucun ELO reçu : le service de classement ne répond pas. */
  readonly hasFinished = computed(() => this.matches().some(m => m.status === 'FINISHED'));
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly totalMatches = signal(0);

  constructor() {
    effect(() => { const id = this.id(); this.profile.set(null); this.page.set(0); this.load(id); });
  }

  private load(id: string) {
    this.live.set(null);
    this.offers.set(0);
    this.equipped.set([]);
    this.api.equippedItems(id).subscribe(e => { if (this.id() === id) this.equipped.set(e); });
    this.api.coachingOffers(id).subscribe(o => { if (this.id() === id) this.offers.set(o.length); });
    this.api.liveStreams({ streamerId: id, size: 1 }).subscribe(s => { if (this.id() === id) this.live.set(s[0] ?? null); });
    this.missing.set(false);
    this.api.player(id).subscribe({ next: p => this.profile.set(p), error: e => this.missing.set(e.status === 404) });
    this.loadMatches(id);
  }
  private loadMatches(id: string) {
    this.api.matches({ playerId: id, page: this.page(), size: 8 }).subscribe(r => {
      this.matches.set(r.content); this.totalPages.set(r.totalPages); this.totalMatches.set(r.totalElements);
    });
  }
  private readonly avatars = inject(AvatarService);
  readonly presets = Array.from({ length: 24 }, (_, i) => `av-${String(i + 1).padStart(2, '0')}`);
  readonly busy = signal(false);
  readonly p0 = () => this.profile()!;
  /** Choix actuel du joueur connecté : "av-NN", "custom:…" ou rien (avatar par défaut). */
  current() { return this.avatars.overrides()[this.auth.playerId() ?? ''] ?? ''; }
  hasChoice() { return !!this.current(); }

  private run(op: import('rxjs').Observable<unknown>, ok: string) {
    this.busy.set(true);
    op.subscribe({ next: () => { this.busy.set(false); this.toast.ok(ok); }, error: () => this.busy.set(false) });
  }
  choose(key: string) { this.run(this.avatars.choose(this.auth.playerId()!, key), 'Avatar mis à jour ✨'); }
  resetAvatar() { this.run(this.avatars.reset(this.auth.playerId()!), 'Avatar par défaut rétabli'); }
  async onFile(ev: Event) {
    const input = ev.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    try {
      const blob = await toAvatarBlob(file);
      this.run(this.avatars.upload(this.auth.playerId()!, blob), 'Photo mise à jour ✨');
    } catch (e) {
      this.toast.err((e as Error).message || "Image illisible");
    }
  }

  openEdit(p: PlayerProfile) {
    this.form = { displayName: p.displayName, bio: p.bio ?? '' };
    this.editing.set(true);
  }
  save() {
    this.saving.set(true);
    this.api.updateMe({ displayName: this.form.displayName.trim(), bio: this.form.bio.trim() }).subscribe({
      next: me => {
        this.saving.set(false); this.editing.set(false);
        this.auth.setDisplayName(me.displayName);
        this.toast.ok('Profil mis à jour ✨');
        this.load(this.id());
      },
      error: () => this.saving.set(false),
    });
  }
  goTo(p: number) { this.page.set(p); this.loadMatches(this.id()); }

  winRate(r: { wins: number; matchesPlayed: number }) { return r.matchesPlayed ? Math.round((r.wins / r.matchesPlayed) * 100) : 0; }
  bestElo(p: PlayerProfile) { return p.ratings.length ? Math.max(...p.ratings.map(r => r.elo)) : '—'; }
  private isFirst(m: Match, id: string) { return m.firstPlayerId === id; }
  opp(m: Match, id: string) { return this.isFirst(m, id) ? { id: m.secondPlayerId, name: m.secondPlayerName } : { id: m.firstPlayerId, name: m.firstPlayerName }; }
  mine(m: Match, id: string) { return (this.isFirst(m, id) ? m.firstPlayerScore : m.secondPlayerScore) ?? '–'; }
  theirs(m: Match, id: string) { return (this.isFirst(m, id) ? m.secondPlayerScore : m.firstPlayerScore) ?? '–'; }
}
