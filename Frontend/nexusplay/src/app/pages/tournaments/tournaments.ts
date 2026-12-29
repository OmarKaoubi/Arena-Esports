import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Subject, debounceTime } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { Tournament, TournamentForm, TournamentStatus } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { Modal } from '../../shared/modal';
import { Pagination } from '../../shared/pagination';
import { TournamentCard } from '../../shared/tournament-card';
import { GamesService } from '../../core/games.service';

@Component({
  selector: 'app-tournaments',
  imports: [FormsModule, TournamentCard, Pagination, Modal],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h1>Tournois</h1><p>Inscris-toi aux tournois ouverts et suis les compétitions de la plateforme.</p></div>
        @if (auth.canWrite()) { <button class="btn" (click)="openCreate()">＋ Nouveau tournoi</button> }
      </div>

      <div class="row spread" style="margin-bottom:20px">
        <div class="chips">
          @for (f of filters; track f.value) {
            <button class="chip" [class.on]="status() === f.value" (click)="setStatus(f.value)">{{ f.label }}</button>
          }
        </div>
        <div class="row filters">
          <select aria-label="Filtrer par jeu" [ngModel]="gameId()" (ngModelChange)="setGame($event)">
            <option [ngValue]="null">Tous les jeux</option>
            @for (g of games.all(); track g.id) { <option [ngValue]="g.id">{{ g.name }}</option> }
          </select>
          <input type="search" aria-label="Rechercher un tournoi" placeholder="Rechercher un tournoi" [ngModel]="q()" (ngModelChange)="onSearch($event)">
        </div>
      </div>

      @if (loading()) {
        <div class="grid cols-3">@for (i of [1,2,3]; track i) { <div class="skeleton" style="height:210px"></div> }</div>
      } @else {
        <div class="grid cols-3">
          @for (t of items(); track t.id) {
            <app-tournament-card [t]="t">
              @if (t.status === 'OPEN') {
                @if (t.registered) { <span class="reg">✓ Tu es inscrit</span> }
                @else if (t.maxParticipants && t.participantCount >= t.maxParticipants) { <span class="muted small">Complet</span> }
                @else { <button class="btn sm" (click)="quickRegister($event, t)">S'inscrire</button> }
              }
            </app-tournament-card>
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
          <label class="f">Jeu<select name="gameId" [(ngModel)]="form.gameId" required>@for (g of games.active(); track g.id) { <option [ngValue]="g.id">{{ g.name }}</option> }</select></label>
          <label class="f">Joueurs max<input name="max" type="number" min="2" [(ngModel)]="form.maxParticipants" placeholder="8"></label>
          <label class="f">Début<input name="start" type="datetime-local" [(ngModel)]="form.startDate"></label>
          <label class="f">Fin<input name="end" type="datetime-local" [(ngModel)]="form.endDate"></label>
          <p class="full muted small" style="margin:0">Astuce : un nombre de joueurs en 2, 4, 8, 16… permet de générer le bracket automatiquement.</p>
          <div class="full row" style="justify-content:flex-end">
            <button type="button" class="btn ghost" (click)="creating.set(false)">Annuler</button>
            <button class="btn" [disabled]="f.invalid || saving()">Créer le tournoi</button>
          </div>
        </form>
      </app-modal>
    }
  `,
  styles: [`
    .filters { flex-wrap: nowrap; } .filters > * { max-width: 230px; } .reg { color: var(--green); font-weight: 700; font-size: 13px; }
    @media (max-width: 600px) { .filters { width: 100%; } }
  `],
})
export class Tournaments {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);

  readonly filters: { value: TournamentStatus | ''; label: string }[] = [
    { value: '', label: 'Tous' }, { value: 'OPEN', label: 'Inscriptions ouvertes' }, { value: 'IN_PROGRESS', label: 'En cours' },
    { value: 'FINISHED', label: 'Terminés' }, { value: 'DRAFT', label: 'Brouillons' }, { value: 'CANCELLED', label: 'Annulés' },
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
  readonly games = inject(GamesService);
  /** Jeu choisi, ou ?jeu= dans l'adresse (lien depuis la fiche du jeu). */
  readonly gameId = signal<number | null>(Number(inject(ActivatedRoute).snapshot.queryParamMap.get('jeu')) || null);
  form: TournamentForm = this.blank();

  private readonly search$ = new Subject<string>();

  constructor() {
    this.search$.pipe(debounceTime(300)).subscribe(v => { this.q.set(v); this.page.set(0); this.load(); });
    this.load();
  }

  private blank(): TournamentForm {
    return { name: '', gameId: this.gameId() ?? this.games.active()[0]?.id ?? 1, startDate: null, endDate: null, maxParticipants: 8 };
  }

  load() {
    this.loading.set(true);
    this.api.tournaments({ status: this.status(), gameId: this.gameId(), q: this.q(), page: this.page(), size: 9 }).subscribe({
      next: p => { this.items.set(p.content); this.totalPages.set(p.totalPages); this.total.set(p.totalElements); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  setStatus(s: TournamentStatus | '') { this.status.set(s); this.page.set(0); this.load(); }
  setGame(id: number | null) { this.gameId.set(id); this.page.set(0); this.load(); }
  onSearch(v: string) { this.search$.next(v); }
  goTo(p: number) { this.page.set(p); this.load(); }

  quickRegister(e: Event, t: Tournament) {
    e.preventDefault(); e.stopPropagation();
    this.api.register(t.id).subscribe(() => { this.toast.ok(`Inscrit à ${t.name} !`); this.load(); });
  }

  openCreate() { this.form = this.blank(); this.creating.set(true); }
  create() {
    this.saving.set(true);
    const body = { ...this.form, startDate: this.form.startDate || null, endDate: this.form.endDate || null, maxParticipants: this.form.maxParticipants || null };
    this.api.createTournament(body).subscribe({
      next: t => { this.saving.set(false); this.creating.set(false); this.toast.ok('Tournoi créé — ouvre-le pour accepter les inscriptions'); this.router.navigate(['/tournaments', t.id]); },
      error: () => this.saving.set(false),
    });
  }
}
