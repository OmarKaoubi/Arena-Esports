import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Subject, debounceTime } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { Tournament, TournamentForm, TournamentStatus } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { Modal } from '../../shared/modal';
import { Pagination } from '../../shared/pagination';
import { StatusBadge } from '../../shared/status-badge';

@Component({
  selector: 'app-tournaments',
  imports: [FormsModule, RouterLink, DatePipe, StatusBadge, Pagination, Modal],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h1>Tournois</h1><p>Crée, ouvre et suis les compétitions de la plateforme.</p></div>
        @if (auth.canWrite()) { <button class="btn" (click)="openCreate()">＋ Nouveau tournoi</button> }
      </div>

      <div class="row spread" style="margin-bottom:20px">
        <div class="chips">
          @for (f of filters; track f.value) {
            <button class="chip" [class.on]="status() === f.value" (click)="setStatus(f.value)">{{ f.label }}</button>
          }
        </div>
        <input class="search" placeholder="🔍 Rechercher un tournoi…" [ngModel]="q()" (ngModelChange)="onSearch($event)">
      </div>

      @if (loading()) {
        <div class="grid cols-3">@for (i of [1,2,3]; track i) { <div class="skeleton" style="height:190px"></div> }</div>
      } @else {
        <div class="grid cols-3">
          @for (t of items(); track t.id) {
            <a class="card hover tc" [routerLink]="['/tournaments', t.id]">
              <div class="row spread"><app-status [status]="t.status" /><span class="game">🎮 Jeu #{{ t.gameId }}</span></div>
              <h3>{{ t.name }}</h3>
              <div class="meta muted small">
                <span>📅 {{ t.startDate ? (t.startDate | date: 'd MMM y, HH:mm') : 'Date à définir' }}</span>
                <span>👥 {{ t.maxParticipants ? t.maxParticipants + ' joueurs max' : 'Illimité' }}</span>
              </div>
              <div class="bar"><i [style.width.%]="progress(t.status)"></i></div>
            </a>
          } @empty {
            <div class="empty" style="grid-column:1/-1"><div class="big">🏆</div>Aucun tournoi ne correspond à ta recherche.</div>
          }
        </div>
        <app-pagination [page]="page()" [totalPages]="totalPages()" [total]="total()" (go)="goTo($event)" />
      }
    </div>

    @if (creating()) {
      <app-modal title="Nouveau tournoi" (closed)="creating.set(false)">
        <form class="form-grid" (ngSubmit)="create()" #f="ngForm">
          <label class="f full">Nom<input name="name" [(ngModel)]="form.name" required placeholder="Spring Cup"></label>
          <label class="f">Jeu (id)<input name="gameId" type="number" min="1" [(ngModel)]="form.gameId" required></label>
          <label class="f">Joueurs max<input name="max" type="number" min="2" [(ngModel)]="form.maxParticipants" placeholder="16"></label>
          <label class="f">Début<input name="start" type="datetime-local" [(ngModel)]="form.startDate"></label>
          <label class="f">Fin<input name="end" type="datetime-local" [(ngModel)]="form.endDate"></label>
          <div class="full row" style="justify-content:flex-end">
            <button type="button" class="btn ghost" (click)="creating.set(false)">Annuler</button>
            <button class="btn" [disabled]="f.invalid || saving()">Créer le tournoi</button>
          </div>
        </form>
      </app-modal>
    }
  `,
  styles: [`
    .search { max-width: 300px; }
    .tc { display: flex; flex-direction: column; gap: 14px; min-height: 190px; }
    .tc h3 { font-size: 22px; } .game { font-size: 12px; color: var(--muted); font-weight: 600; }
    .meta { display: flex; flex-direction: column; gap: 4px; margin-top: -4px; } .tc .bar { margin-top: auto; }
  `],
})
export class Tournaments {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);

  readonly filters: { value: TournamentStatus | ''; label: string }[] = [
    { value: '', label: 'Tous' }, { value: 'DRAFT', label: 'Brouillons' }, { value: 'OPEN', label: 'Ouverts' },
    { value: 'IN_PROGRESS', label: 'En cours' }, { value: 'FINISHED', label: 'Terminés' }, { value: 'CANCELLED', label: 'Annulés' },
  ];

  readonly items = signal<Tournament[]>([]);
  readonly loading = signal(true);
  readonly status = signal<TournamentStatus | ''>('');
  readonly q = signal('');
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly total = signal(0);
  readonly creating = signal(false);
  readonly saving = signal(false);
  form: TournamentForm = this.blank();

  private readonly search$ = new Subject<string>();

  constructor() {
    this.search$.pipe(debounceTime(300)).subscribe(v => { this.q.set(v); this.page.set(0); this.load(); });
    this.load();
  }

  private blank(): TournamentForm {
    return { name: '', gameId: 1, startDate: null, endDate: null, maxParticipants: 16 };
  }

  load() {
    this.loading.set(true);
    this.api.tournaments({ status: this.status(), q: this.q(), page: this.page(), size: 9 }).subscribe({
      next: p => { this.items.set(p.content); this.totalPages.set(p.totalPages); this.total.set(p.totalElements); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  setStatus(s: TournamentStatus | '') { this.status.set(s); this.page.set(0); this.load(); }
  onSearch(v: string) { this.search$.next(v); }
  goTo(p: number) { this.page.set(p); this.load(); }
  progress(s: TournamentStatus) { return { DRAFT: 8, OPEN: 30, IN_PROGRESS: 65, FINISHED: 100, CANCELLED: 100 }[s]; }

  openCreate() { this.form = this.blank(); this.creating.set(true); }
  create() {
    this.saving.set(true);
    const body = { ...this.form, startDate: this.form.startDate || null, endDate: this.form.endDate || null, maxParticipants: this.form.maxParticipants || null };
    this.api.createTournament(body).subscribe({
      next: t => { this.saving.set(false); this.creating.set(false); this.toast.ok('Tournoi créé — ouvre-le pour accepter des matchs'); this.router.navigate(['/tournaments', t.id]); },
      error: () => this.saving.set(false),
    });
  }
}
