import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { Match, Player as PlayerModel, Tournament } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { GamesService } from '../../core/games.service';
import { Art } from '../../shared/art';
import { Modal } from '../../shared/modal';
import { Player } from '../../shared/player';
import { StatusBadge } from '../../shared/status-badge';

@Component({
  selector: 'app-tournament-detail',
  imports: [FormsModule, RouterLink, DatePipe, StatusBadge, Modal, Player, Art],
  template: `
    <div class="page">
      <a class="muted small" routerLink="/tournaments">← Tous les tournois</a>

      @if (tournament(); as t) {
        <div class="head card" [style.--accent]="game()?.accent">
          <img class="bg" [appArt]="game()?.backgroundUrl" [slug]="game()?.slug" alt="">
          <div>
            <div class="row"><app-status [status]="t.status" />@if (game(); as g) { <a class="gm" [routerLink]="['/games', g.slug]">{{ g.name }}</a> }</div>
            <h1 style="margin:8px 0 4px">{{ t.name }}</h1>
            <p class="muted" style="margin:0">
              📅 {{ t.startDate ? (t.startDate | date: 'd MMM y, HH:mm') : 'Date à définir' }}
              @if (t.endDate) { → {{ t.endDate | date: 'd MMM y, HH:mm' }} }
            </p>
            @if (champion(); as c) {
              <div class="champ">🏆 Champion : <b>{{ c.name }}</b></div>
            }
          </div>
          <div class="stats">
            <div><b>{{ t.participantCount }}</b><span>/ {{ t.maxParticipants ?? '∞' }} joueurs</span></div>
            <div><b>{{ matches().length }}</b><span>matchs</span></div>
            <div><b>{{ doneCount() }}</b><span>terminés</span></div>
          </div>

          <div class="row actions">
            <!-- tout joueur connecté ; un visiteur est invité à se connecter -->
            @if (t.status === 'OPEN') {
              @if (!auth.isLoggedIn()) {
                <button class="btn" (click)="auth.login()">Se connecter pour s'inscrire</button>
              } @else if (t.registered) {
                <span class="reg">✓ Tu es inscrit</span>
                <button class="btn ghost" (click)="unregister()">Se désinscrire</button>
              } @else if (hasMatches()) {
                <span class="muted">Inscriptions closes : le tirage est fait</span>
              } @else if (isFull()) {
                <span class="muted">Tournoi complet</span>
              } @else {
                <button class="btn" (click)="register()">S'inscrire au tournoi</button>
              }
            }
            <!-- organisateur / admin -->
            @if (auth.canWrite()) {
              @if (t.status === 'DRAFT') { <button class="btn" (click)="tAction('open')">Ouvrir les inscriptions</button> }
              @if (t.status === 'OPEN' && !hasMatches()) {
                <button class="btn" [disabled]="!bracketPossible()" (click)="bracket()">⚡ Générer le bracket</button>
              }
              @if (t.status === 'IN_PROGRESS' && nextRoundReady()) { <button class="btn" (click)="nextRound()">➡ Tour suivant</button> }
              @if (t.status === 'OPEN' || t.status === 'IN_PROGRESS') { <button class="btn ghost" (click)="openAdd()">＋ Match manuel</button> }
              @if (t.status === 'IN_PROGRESS') { <button class="btn ok" (click)="tAction('finish')">Clôturer</button> }
              @if (t.status !== 'FINISHED' && t.status !== 'CANCELLED') { <button class="btn danger" (click)="tAction('cancel')">Annuler le tournoi</button> }
            }
            @if (auth.isAdmin()) { <button class="btn ghost" (click)="remove()">🗑 Supprimer</button> }
          </div>
          @if (auth.canWrite() && t.status === 'OPEN' && !hasMatches() && !bracketPossible()) {
            <p class="muted small hint">Le bracket automatique demande 2, 4, 8 ou 16 joueurs inscrits (actuellement {{ t.participantCount }}).</p>
          }
        </div>

        <h2 style="margin:30px 0 16px">Bracket</h2>
        @if (rounds().length) {
          <div class="bracket">
            @for (r of rounds(); track r.round) {
              <div class="col">
                <h4>{{ roundName(r.round) }}</h4>
                <div class="matches">
                  @for (m of r.matches; track m.id) {
                    <div class="m" [class.live]="m.status === 'LIVE'" [class.mine]="isMine(m)">
                      <div class="p" [class.win]="m.winnerId === m.firstPlayerId" [class.lose]="m.winnerId && m.winnerId !== m.firstPlayerId">
                        <app-player [id]="m.firstPlayerId" [name]="m.firstPlayerName" [size]="26" [link]="true" /><b class="sc">{{ m.firstPlayerScore ?? '–' }}</b>
                      </div>
                      <div class="p" [class.win]="m.winnerId === m.secondPlayerId" [class.lose]="m.winnerId && m.winnerId !== m.secondPlayerId">
                        <app-player [id]="m.secondPlayerId" [name]="m.secondPlayerName" [size]="26" [link]="true" /><b class="sc">{{ m.secondPlayerScore ?? '–' }}</b>
                      </div>
                      <div class="foot">
                        <app-status [status]="m.status" /><span class="muted small">#{{ m.id }}</span>
                        @if (auth.canWrite()) {
                          <span class="row" style="margin-left:auto;gap:6px">
                            @if (m.status === 'SCHEDULED') { <button class="btn sm" (click)="mAction(m, 'start')">▶ Lancer</button> }
                            @if (m.status === 'LIVE') { <button class="btn sm ok" (click)="openFinish(m)">🏁 Terminer</button> }
                            @if (m.status === 'SCHEDULED' || m.status === 'LIVE') { <button class="btn sm ghost" title="Annuler le match" (click)="mAction(m, 'cancel')">✕</button> }
                            @if (auth.isAdmin() && m.status !== 'FINISHED') { <button class="btn sm ghost" title="Supprimer" (click)="deleteMatch(m)">🗑</button> }
                          </span>
                        }
                      </div>
                    </div>
                  }
                </div>
              </div>
            }
          </div>
        } @else {
          <div class="empty"><div class="big">⚔️</div>
            @if (t.status === 'DRAFT') { Le tournoi n'est pas encore ouvert. }
            @else if (t.status === 'OPEN') { Les inscriptions sont ouvertes. Le bracket sera généré quand assez de joueurs seront inscrits. }
            @else { Aucun match pour ce tournoi. }
          </div>
        }

        <div class="row spread" style="margin:34px 0 14px">
          <h2>Joueurs inscrits <span class="muted">({{ participants().length }})</span></h2>
          @if (auth.canWrite() && t.status === 'OPEN') { <button class="btn ghost sm" (click)="openAddPlayer()">＋ Inscrire un joueur</button> }
        </div>
        <div class="grid cols-4">
          @for (p of participants(); track p.id) {
            <div class="card pl" [class.mine]="p.id === auth.playerId()">
              <app-player [id]="p.id" [name]="p.displayName" [size]="40" [link]="true" />
              @if (auth.canWrite() && t.status === 'OPEN' && !playerHasMatch(p.id)) {
                <button class="x" title="Retirer du tournoi" (click)="removePlayer(p)">✕</button>
              }
            </div>
          } @empty { <div class="empty" style="grid-column:1/-1">Personne n'est encore inscrit.</div> }
        </div>
      } @else if (missing()) {
        <div class="empty" style="margin-top:14px"><div class="big">🔍</div>Ce tournoi n'existe pas ou a été supprimé.</div>
      } @else {
        <div class="skeleton" style="height:180px;margin-top:14px"></div>
      }
    </div>

    @if (adding()) {
      <app-modal title="Ajouter un match" (closed)="adding.set(false)">
        <form class="form-grid" (ngSubmit)="addMatch()" #f="ngForm">
          <label class="f">Joueur 1
            <select name="p1" [(ngModel)]="p1" required>
              <option value="" disabled>Choisir…</option>
              @for (p of participants(); track p.id) { <option [value]="p.id">{{ p.displayName }}</option> }
            </select></label>
          <label class="f">Joueur 2
            <select name="p2" [(ngModel)]="p2" required>
              <option value="" disabled>Choisir…</option>
              @for (p of participants(); track p.id) { <option [value]="p.id">{{ p.displayName }}</option> }
            </select></label>
          <label class="f">Round<input name="round" type="number" min="1" [(ngModel)]="round"></label>
          <label class="f">Planifié le<input name="at" type="datetime-local" [(ngModel)]="at"></label>
          <div class="full row" style="justify-content:flex-end">
            <button type="button" class="btn ghost" (click)="adding.set(false)">Annuler</button>
            <button class="btn" [disabled]="f.invalid || p1 === p2">Créer le match</button>
          </div>
        </form>
      </app-modal>
    }

    @if (addingPlayer()) {
      <app-modal title="Inscrire un joueur" (closed)="addingPlayer.set(false)">
        <form class="form-grid" (ngSubmit)="addPlayer()" #g="ngForm">
          <label class="f full">Joueur
            <select name="pl" [(ngModel)]="playerToAdd" required>
              <option value="" disabled>Choisir…</option>
              @for (p of availablePlayers(); track p.id) { <option [value]="p.id">{{ p.displayName }} (&#64;{{ p.username }})</option> }
            </select></label>
          <div class="full row" style="justify-content:flex-end">
            <button type="button" class="btn ghost" (click)="addingPlayer.set(false)">Annuler</button>
            <button class="btn" [disabled]="g.invalid">Inscrire</button>
          </div>
        </form>
      </app-modal>
    }

    @if (finishing(); as m) {
      <app-modal title="Terminer le match" (closed)="finishing.set(null)">
        <div class="score">
          <div class="side"><app-player [id]="m.firstPlayerId" [name]="m.firstPlayerName" [size]="54" [label]="false" /><span>{{ m.firstPlayerName }}</span>
            <div class="step"><button class="chip" (click)="s1 = max0(s1 - 1)">−</button><input type="number" min="0" [(ngModel)]="s1"><button class="chip" (click)="s1 = s1 + 1">＋</button></div></div>
          <b class="vs">VS</b>
          <div class="side"><app-player [id]="m.secondPlayerId" [name]="m.secondPlayerName" [size]="54" [label]="false" /><span>{{ m.secondPlayerName }}</span>
            <div class="step"><button class="chip" (click)="s2 = max0(s2 - 1)">−</button><input type="number" min="0" [(ngModel)]="s2"><button class="chip" (click)="s2 = s2 + 1">＋</button></div></div>
        </div>
        <p class="muted small" style="text-align:center">Pas de match nul — l'ELO des deux joueurs sera mis à jour automatiquement.</p>
        <div class="row" style="justify-content:flex-end;margin-top:12px">
          <button class="btn ghost" (click)="finishing.set(null)">Annuler</button>
          <button class="btn ok" [disabled]="s1 === s2" (click)="finish(m)">Valider le résultat</button>
        </div>
      </app-modal>
    }
  `,
  styles: [`
    .head { display: grid; grid-template-columns: 1fr auto; gap: 18px 30px; margin-top: 14px; align-items: center;
            --accent: var(--violet); position: relative; overflow: hidden; isolation: isolate; padding: 34px 28px 24px; }
    .bg { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: 50% 25%; z-index: -2; } .head::before { content: ''; position: absolute; inset: 0; z-index: -1; background: linear-gradient(90deg, rgba(8,10,20,.94) 30%, rgba(8,10,20,.55)); }
    .gm { font-weight: 700; color: color-mix(in srgb, var(--accent) 65%, white); } .gm:hover { text-decoration: underline; }
    .stats { display: flex; gap: 26px; } .stats div { display: flex; flex-direction: column; align-items: center; }
    .stats b { font: 700 32px var(--font-display); line-height: 1; } .stats span { font-size: 12px; color: var(--muted); }
    .actions { grid-column: 1 / -1; } .hint { grid-column: 1 / -1; margin: -6px 0 0; }
    .reg { color: var(--green); font-weight: 700; }
    .champ { margin-top: 12px; display: inline-block; padding: 8px 16px; border-radius: 12px; font-size: 16px; background: linear-gradient(90deg, rgba(255,213,74,.22), transparent); border: 1px solid rgba(255,213,74,.4); }
    @media (max-width: 800px) { .head { grid-template-columns: 1fr; } }
    .bracket { display: flex; gap: 46px; overflow-x: auto; padding: 4px 4px 20px; }
    .col { min-width: 300px; display: flex; flex-direction: column; } .col h4 { color: var(--muted); font-size: 13px; text-transform: uppercase; letter-spacing: 1.4px; margin-bottom: 14px; }
    .matches { display: flex; flex-direction: column; justify-content: space-around; gap: 18px; flex: 1; }
    .m { background: #12152b; border: 1px solid var(--line); border-radius: 14px; overflow: hidden; position: relative; box-shadow: var(--shadow); transition: transform .15s; }
    .m:hover { transform: translateY(-2px); }
    .m.mine { border-color: var(--cyan); }
    .m.live { border-color: var(--pink); box-shadow: 0 0 0 1px var(--pink), 0 0 30px rgba(255,61,113,.25); }
    .col:not(:last-child) .m::after { content: ''; position: absolute; right: -46px; top: 50%; width: 46px; border-top: 2px solid var(--line); }
    .p { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 10px 14px; }
    .p + .p { border-top: 1px solid var(--line); }
    .p.win { background: linear-gradient(90deg, rgba(25,230,140,.2), transparent); } .p.win .sc { color: var(--green); }
    .p.lose { opacity: .55; } .sc { font: 700 20px var(--font-display); }
    .foot { display: flex; align-items: center; gap: 10px; padding: 9px 12px; background: rgba(255,255,255,.035); border-top: 1px solid var(--line); flex-wrap: wrap; }
    .pl { display: flex; align-items: center; justify-content: space-between; padding: 14px 16px; } .pl.mine { border-color: var(--cyan); }
    .x { background: none; border: 0; color: var(--muted); cursor: pointer; font-size: 14px; padding: 4px 8px; border-radius: 8px; } .x:hover { color: var(--pink); background: var(--surface-2); }
    .score { display: flex; align-items: center; justify-content: space-around; gap: 10px; padding: 14px 0; }
    .score .side { display: flex; flex-direction: column; align-items: center; gap: 8px; font-weight: 600; text-align: center; } .vs { font: 700 26px var(--font-display); color: var(--muted); }
    .step { display: flex; align-items: center; gap: 8px; } .step input { width: 74px; text-align: center; font: 700 26px var(--font-display); padding: 6px; }
  `],
})
export class TournamentDetail {
  readonly id = input.required<string>();           // paramètre de route (withComponentInputBinding)

  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);

  private readonly games = inject(GamesService);
  readonly tournament = signal<Tournament | null>(null);
  readonly game = computed(() => this.games.get(this.tournament()?.gameId));
  readonly missing = signal(false);
  readonly matches = signal<Match[]>([]);
  readonly participants = signal<PlayerModel[]>([]);
  readonly allPlayers = signal<PlayerModel[]>([]);
  readonly adding = signal(false);
  readonly addingPlayer = signal(false);
  readonly finishing = signal<Match | null>(null);

  p1 = ''; p2 = ''; round: number | null = 1; at: string | null = null;
  playerToAdd = '';
  s1 = 2; s2 = 1;

  readonly hasMatches = computed(() => this.matches().length > 0);
  readonly doneCount = computed(() => this.matches().filter(m => m.status === 'FINISHED').length);
  readonly isFull = computed(() => { const t = this.tournament(); return !!t?.maxParticipants && t.participantCount >= t.maxParticipants; });
  readonly bracketPossible = computed(() => {
    const n = this.tournament()?.participantCount ?? 0;
    return n >= 2 && (n & (n - 1)) === 0;
  });
  readonly rounds = computed(() => {
    const byRound = new Map<number, Match[]>();
    [...this.matches()].sort((a, b) => a.id - b.id).forEach(m => {
      const r = m.round ?? 0;
      byRound.set(r, [...(byRound.get(r) ?? []), m]);
    });
    return [...byRound.entries()].sort((a, b) => a[0] - b[0]).map(([round, matches]) => ({ round, matches }));
  });
  readonly nextRoundReady = computed(() => {
    const last = this.rounds().filter(r => r.round > 0).at(-1);
    const slots = this.slots(last?.matches ?? []);
    return slots.length > 1 && slots.every(m => m.status === 'FINISHED');
  });
  readonly champion = computed(() => {
    const t = this.tournament();
    const last = this.rounds().filter(r => r.round > 0).at(-1);
    const slots = this.slots(last?.matches ?? []);
    if (t?.status !== 'FINISHED' || slots.length !== 1) return null;
    const f = slots[0];
    if (!f.winnerId) return null;
    return { id: f.winnerId, name: f.winnerId === f.firstPlayerId ? f.firstPlayerName : f.secondPlayerName };
  });
  readonly availablePlayers = computed(() => {
    const inside = new Set(this.participants().map(p => p.id));
    return this.allPlayers().filter(p => !inside.has(p.id));
  });

  constructor() {
    queueMicrotask(() => this.load());
  }

  /** Places d'un tour : un match annulé puis recréé entre les deux mêmes joueurs n'en occupe qu'une (même règle que l'API). */
  private slots(matches: Match[]): Match[] {
    const byPair = new Map<string, Match>();
    matches.forEach(m => {
      const pair = [m.firstPlayerId, m.secondPlayerId].sort().join('|');
      const old = byPair.get(pair);
      if (!old || old.status === 'CANCELLED') byPair.set(pair, m);
    });
    return [...byPair.values()];
  }

  max0(n: number) { return Math.max(0, n); }
  isMine(m: Match) { const me = this.auth.playerId(); return m.firstPlayerId === me || m.secondPlayerId === me; }
  playerHasMatch(id: string) { return this.matches().some(m => m.firstPlayerId === id || m.secondPlayerId === id); }
  roundName(r: number) {
    if (!r) return 'Hors round';
    const n = this.slots(this.rounds().find(x => x.round === r)?.matches ?? []).length;
    return ({ 1: 'Finale', 2: 'Demi-finales', 4: 'Quarts de finale', 8: 'Huitièmes de finale' } as Record<number, string>)[n] ?? `Round ${r}`;
  }

  load() {
    const id = Number(this.id());
    forkJoin({ t: this.api.tournament(id), m: this.api.matches({ tournamentId: id, size: 200 }), p: this.api.participants(id) })
      .subscribe({
        next: r => { this.tournament.set(r.t); this.matches.set(r.m.content); this.participants.set(r.p); },
        error: e => this.missing.set(e.status === 404 || e.status === 400),
      });
  }

  private done(msg: string) { this.toast.ok(msg); this.load(); }

  register() { this.api.register(Number(this.id())).subscribe(() => this.done('Inscription confirmée 🎮')); }
  unregister() { this.api.unregister(Number(this.id())).subscribe(() => this.done('Tu es désinscrit')); }

  tAction(a: 'open' | 'finish' | 'cancel') {
    if (a === 'cancel' && !confirm('Annuler ce tournoi ? Ses matchs non terminés seront annulés aussi.')) return;
    const last = this.rounds().filter(r => r.round > 0).at(-1);
    if (a === 'finish' && this.slots(last?.matches ?? []).length > 1
      && !confirm("La finale n'a pas été jouée : le tournoi n'aura pas de champion. Le clôturer quand même ?")) return;
    this.api.tournamentAction(Number(this.id()), a).subscribe(() =>
      this.done({ open: 'Inscriptions ouvertes', finish: 'Tournoi clôturé', cancel: 'Tournoi annulé' }[a]));
  }
  bracket() { this.api.generateBracket(Number(this.id())).subscribe(() => this.done('Bracket généré (têtes de série par ELO)')); }
  nextRound() { this.api.nextRound(Number(this.id())).subscribe(() => this.done('Tour suivant généré avec les vainqueurs')); }

  remove() {
    if (!confirm('Supprimer définitivement ce tournoi ?')) return;
    this.api.deleteTournament(Number(this.id())).subscribe(() => { this.toast.ok('Tournoi supprimé'); this.router.navigate(['/tournaments']); });
  }

  openAdd() { this.p1 = ''; this.p2 = ''; this.round = this.rounds().at(-1)?.round || 1; this.at = null; this.adding.set(true); }
  addMatch() {
    const t = this.tournament()!;
    this.api.createMatch({ tournamentId: t.id, gameId: t.gameId, firstPlayerId: this.p1, secondPlayerId: this.p2, round: this.round || null, scheduledAt: this.at || null })
      .subscribe(() => { this.adding.set(false); this.done('Match créé'); });
  }

  openAddPlayer() {
    this.playerToAdd = '';
    this.api.players({ size: 100 }).subscribe(p => { this.allPlayers.set(p.content); this.addingPlayer.set(true); });
  }
  addPlayer() {
    this.api.addParticipant(Number(this.id()), this.playerToAdd).subscribe(() => { this.addingPlayer.set(false); this.done('Joueur inscrit'); });
  }
  removePlayer(p: PlayerModel) {
    this.api.removeParticipant(Number(this.id()), p.id).subscribe(() => this.done(`${p.displayName} retiré du tournoi`));
  }

  mAction(m: Match, a: 'start' | 'cancel') {
    this.api.matchAction(m.id, a).subscribe(() => this.done(a === 'start' ? 'Match lancé 🔴' : 'Match annulé'));
  }
  deleteMatch(m: Match) {
    if (!confirm(`Supprimer le match #${m.id} ?`)) return;
    this.api.deleteMatch(m.id).subscribe(() => this.done('Match supprimé'));
  }

  openFinish(m: Match) { this.s1 = 2; this.s2 = 1; this.finishing.set(m); }
  finish(m: Match) {
    this.api.finishMatch(m.id, this.s1, this.s2).subscribe(() => {
      this.finishing.set(null);
      this.done('Match terminé — ELO mis à jour, événement MatchFinished publié');
    });
  }
}
