import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { Match, Tournament } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { Modal } from '../../shared/modal';
import { Player } from '../../shared/player';
import { StatusBadge } from '../../shared/status-badge';

@Component({
  selector: 'app-tournament-detail',
  imports: [FormsModule, RouterLink, DatePipe, StatusBadge, Modal, Player],
  template: `
    <div class="page">
      <a class="muted small" routerLink="/tournaments">← Tous les tournois</a>

      @if (tournament(); as t) {
        <div class="head card">
          <div>
            <div class="row"><app-status [status]="t.status" /><span class="muted small">🎮 Jeu #{{ t.gameId }}</span></div>
            <h1 style="margin:8px 0 4px">{{ t.name }}</h1>
            <p class="muted" style="margin:0">
              📅 {{ t.startDate ? (t.startDate | date: 'd MMM y, HH:mm') : 'Date à définir' }}
              @if (t.endDate) { → {{ t.endDate | date: 'd MMM y, HH:mm' }} }
            </p>
          </div>
          <div class="stats">
            <div><b>{{ players() }}</b><span>/ {{ t.maxParticipants ?? '∞' }} joueurs</span></div>
            <div><b>{{ matches().length }}</b><span>matchs</span></div>
            <div><b>{{ doneCount() }}</b><span>terminés</span></div>
          </div>
          @if (auth.canWrite()) {
            <div class="row actions">
              @if (t.status === 'DRAFT') { <button class="btn" (click)="tAction('open')">Ouvrir le tournoi</button> }
              @if (t.status === 'OPEN' || t.status === 'IN_PROGRESS') { <button class="btn" (click)="openAdd()">＋ Ajouter un match</button> }
              @if (t.status === 'IN_PROGRESS') { <button class="btn ok" (click)="tAction('finish')">Clôturer</button> }
              @if (t.status !== 'FINISHED' && t.status !== 'CANCELLED') { <button class="btn danger" (click)="tAction('cancel')">Annuler</button> }
            </div>
          }
        </div>

        <h2 style="margin:30px 0 16px">Bracket</h2>
        @if (rounds().length) {
          <div class="bracket">
            @for (r of rounds(); track r.round) {
              <div class="col">
                <h4>{{ r.round ? 'Round ' + r.round : 'Hors round' }}</h4>
                <div class="matches">
                  @for (m of r.matches; track m.id) {
                    <div class="m" [class.live]="m.status === 'LIVE'">
                      <div class="p" [class.win]="m.winnerId === m.firstPlayerId" [class.lose]="m.winnerId && m.winnerId !== m.firstPlayerId">
                        <app-player [id]="m.firstPlayerId" [size]="26" /><b class="sc">{{ m.firstPlayerScore ?? '–' }}</b>
                      </div>
                      <div class="p" [class.win]="m.winnerId === m.secondPlayerId" [class.lose]="m.winnerId && m.winnerId !== m.secondPlayerId">
                        <app-player [id]="m.secondPlayerId" [size]="26" /><b class="sc">{{ m.secondPlayerScore ?? '–' }}</b>
                      </div>
                      <div class="foot">
                        <app-status [status]="m.status" /><span class="muted small">#{{ m.id }}</span>
                        @if (auth.canWrite()) {
                          <span class="row" style="margin-left:auto;gap:6px">
                            @if (m.status === 'SCHEDULED') { <button class="btn sm" (click)="mAction(m, 'start')">▶ Lancer</button> }
                            @if (m.status === 'LIVE') { <button class="btn sm ok" (click)="openFinish(m)">🏁 Terminer</button> }
                            @if (m.status === 'SCHEDULED' || m.status === 'LIVE') { <button class="btn sm ghost" title="Annuler" (click)="mAction(m, 'cancel')">✕</button> }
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
          <div class="empty"><div class="big">⚔️</div>Aucun match pour l'instant.
            @if (auth.canWrite() && (t.status === 'OPEN' || t.status === 'IN_PROGRESS')) { <br><br><button class="btn" (click)="openAdd()">＋ Ajouter le premier match</button> }
            @if (t.status === 'DRAFT') { <br>Ouvre le tournoi pour pouvoir ajouter des matchs. }
          </div>
        }
      } @else {
        <div class="skeleton" style="height:180px;margin-top:14px"></div>
      }
    </div>

    @if (adding()) {
      <app-modal title="Ajouter un match" (closed)="adding.set(false)">
        <form class="form-grid" (ngSubmit)="addMatch()" #f="ngForm">
          <label class="f">Joueur 1 (id)<input name="p1" type="number" min="1" [(ngModel)]="p1" required></label>
          <label class="f">Joueur 2 (id)<input name="p2" type="number" min="1" [(ngModel)]="p2" required></label>
          <label class="f">Round<input name="round" type="number" min="1" [(ngModel)]="round"></label>
          <label class="f">Planifié le<input name="at" type="datetime-local" [(ngModel)]="at"></label>
          <div class="full row" style="justify-content:flex-end">
            <button type="button" class="btn ghost" (click)="adding.set(false)">Annuler</button>
            <button class="btn" [disabled]="f.invalid">Créer le match</button>
          </div>
        </form>
      </app-modal>
    }

    @if (finishing(); as m) {
      <app-modal title="Terminer le match" (closed)="finishing.set(null)">
        <div class="score">
          <div class="side"><app-player [id]="m.firstPlayerId" [size]="54" [label]="false" /><span>Joueur #{{ m.firstPlayerId }}</span>
            <div class="step"><button class="chip" (click)="s1 = max0(s1 - 1)">−</button><input type="number" min="0" [(ngModel)]="s1"><button class="chip" (click)="s1 = s1 + 1">＋</button></div></div>
          <b class="vs">VS</b>
          <div class="side"><app-player [id]="m.secondPlayerId" [size]="54" [label]="false" /><span>Joueur #{{ m.secondPlayerId }}</span>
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
            background: linear-gradient(120deg, rgba(124,92,255,.2), transparent 70%), rgba(255,255,255,.03); }
    .stats { display: flex; gap: 26px; } .stats div { display: flex; flex-direction: column; align-items: center; }
    .stats b { font: 700 32px var(--font-display); line-height: 1; } .stats span { font-size: 12px; color: var(--muted); }
    .actions { grid-column: 1 / -1; }
    @media (max-width: 800px) { .head { grid-template-columns: 1fr; } }
    .bracket { display: flex; gap: 46px; overflow-x: auto; padding: 4px 4px 20px; }
    .col { min-width: 290px; display: flex; flex-direction: column; } .col h4 { color: var(--muted); font-size: 13px; text-transform: uppercase; letter-spacing: 1.4px; margin-bottom: 14px; }
    .matches { display: flex; flex-direction: column; justify-content: space-around; gap: 18px; flex: 1; }
    .m { background: #12152b; border: 1px solid var(--line); border-radius: 14px; overflow: hidden; position: relative; box-shadow: var(--shadow); transition: transform .15s; }
    .m:hover { transform: translateY(-2px); }
    .m.live { border-color: var(--pink); box-shadow: 0 0 0 1px var(--pink), 0 0 30px rgba(255,61,113,.25); }
    .col:not(:last-child) .m::after { content: ''; position: absolute; right: -46px; top: 50%; width: 46px; border-top: 2px solid var(--line); }
    .p { display: flex; align-items: center; justify-content: space-between; padding: 10px 14px; }
    .p + .p { border-top: 1px solid var(--line); }
    .p.win { background: linear-gradient(90deg, rgba(25,230,140,.2), transparent); } .p.win .sc { color: var(--green); }
    .p.lose { opacity: .55; } .sc { font: 700 20px var(--font-display); }
    .foot { display: flex; align-items: center; gap: 10px; padding: 9px 12px; background: rgba(255,255,255,.035); border-top: 1px solid var(--line); flex-wrap: wrap; }
    .score { display: flex; align-items: center; justify-content: space-around; gap: 10px; padding: 14px 0; }
    .score .side { display: flex; flex-direction: column; align-items: center; gap: 8px; font-weight: 600; } .vs { font: 700 26px var(--font-display); color: var(--muted); }
    .step { display: flex; align-items: center; gap: 8px; } .step input { width: 74px; text-align: center; font: 700 26px var(--font-display); padding: 6px; }
  `],
})
export class TournamentDetail {
  readonly id = input.required<string>();           // paramètre de route (withComponentInputBinding)

  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  readonly tournament = signal<Tournament | null>(null);
  readonly matches = signal<Match[]>([]);
  readonly adding = signal(false);
  readonly finishing = signal<Match | null>(null);

  p1 = 101; p2 = 102; round: number | null = 1; at: string | null = null;
  s1 = 2; s2 = 1;

  readonly doneCount = computed(() => this.matches().filter(m => m.status === 'FINISHED').length);
  readonly players = computed(() => new Set(this.matches().flatMap(m => [m.firstPlayerId, m.secondPlayerId])).size);
  readonly rounds = computed(() => {
    const byRound = new Map<number, Match[]>();
    [...this.matches()].sort((a, b) => a.id - b.id).forEach(m => {
      const r = m.round ?? 0;
      byRound.set(r, [...(byRound.get(r) ?? []), m]);
    });
    return [...byRound.entries()].sort((a, b) => a[0] - b[0]).map(([round, matches]) => ({ round, matches }));
  });

  constructor() {
    queueMicrotask(() => this.load());
  }

  max0(n: number) { return Math.max(0, n); }

  load() {
    const id = Number(this.id());
    forkJoin({ t: this.api.tournament(id), m: this.api.matches({ tournamentId: id, size: 200 }) })
      .subscribe(r => { this.tournament.set(r.t); this.matches.set(r.m.content); });
  }

  tAction(a: 'open' | 'finish' | 'cancel') {
    this.api.tournamentAction(Number(this.id()), a).subscribe(() => {
      this.toast.ok({ open: 'Tournoi ouvert', finish: 'Tournoi clôturé', cancel: 'Tournoi annulé' }[a]);
      this.load();
    });
  }

  openAdd() { this.p1 = 101; this.p2 = 102; this.round = this.rounds().at(-1)?.round || 1; this.at = null; this.adding.set(true); }
  addMatch() {
    const t = this.tournament()!;
    this.api.createMatch({ tournamentId: t.id, gameId: t.gameId, firstPlayerId: this.p1, secondPlayerId: this.p2, round: this.round || null, scheduledAt: this.at || null })
      .subscribe(() => { this.adding.set(false); this.toast.ok('Match créé'); this.load(); });
  }

  mAction(m: Match, a: 'start' | 'cancel') {
    this.api.matchAction(m.id, a).subscribe(() => { this.toast.ok(a === 'start' ? 'Match lancé 🔴' : 'Match annulé'); this.load(); });
  }

  openFinish(m: Match) { this.s1 = 2; this.s2 = 1; this.finishing.set(m); }
  finish(m: Match) {
    this.api.finishMatch(m.id, this.s1, this.s2).subscribe(() => {
      this.finishing.set(null);
      this.toast.ok('Match terminé — ELO mis à jour, événement MatchFinished publié');
      this.load();
    });
  }
}
