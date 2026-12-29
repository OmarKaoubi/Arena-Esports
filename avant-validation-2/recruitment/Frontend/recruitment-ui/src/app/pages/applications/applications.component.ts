import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { forkJoin } from 'rxjs';
import { STATUS } from '../../activity';
import { Application, Opening, PlayerStats, errorMessage, gameName } from '../../models';
import { config, manages, myId } from '../../auth';
import { PlatformService } from '../../platform.service';
import { RecruitmentService } from '../../recruitment.service';

@Component({
  selector: 'app-applications',
  imports: [FormsModule],
  template: `
    <div class="page-head">
      <div>
        <h1 class="page-title">Candidatures</h1>
        <p class="page-sub">Postuler, accepter, refuser, retirer ou supprimer une candidature.</p>
      </div>
      <div class="admin">👤 {{ who() }}</div>
    </div>

    @if (error()) { <div class="error-box">{{ error() }}</div> }
    @if (info()) { <div class="ok-box">{{ info() }}</div> }

    @if (secured) {
      <div class="panel mine">
        <h3 class="section">Mes résultats</h3>
        @for (s of stats()[me]; track s.gameId) {
          <div class="result"><strong>{{ game(s.gameId) }}</strong> @if (s.elo) { <span>ELO {{ s.elo }}</span> } <span>{{ s.matchesPlayed }} matchs</span> <span class="badge badge-green">{{ s.wins }} victoires</span> <span class="badge badge-red">{{ s.losses }} défaites</span></div>
        } @empty { <span class="by">Aucun match terminé pour le moment. Tes résultats s'ajoutent ici après chaque match.</span> }
      </div>
    }

    <div class="panel">
      <div class="panel-head">
        <h3 class="section">Liste des candidatures</h3>
        <button class="btn btn-primary" (click)="openApply()">＋ Postuler</button>
      </div>

      <div class="toolbar">
        <select [ngModel]="fOpening()" (ngModelChange)="fOpening.set($event)">
          <option value="">Toutes les offres</option>
          @for (o of openings(); track o.id) { <option [value]="o.id">{{ o.title }} (#{{ o.id }})</option> }
        </select>
        <select [ngModel]="fStatus()" (ngModelChange)="fStatus.set($event)">
          <option value="">Tous les statuts</option>
          @for (s of statuses; track s) { <option [value]="s">{{ status[s].label }}</option> }
        </select>
        <input class="grow" placeholder="🔍 Rechercher un joueur ou un message..." [ngModel]="search()" (ngModelChange)="search.set($event)" />
      </div>

      <table class="data">
        <thead>
          <tr><th>#</th><th>Offre</th><th>Joueur</th><th title="Matchs joués sur le jeu de l'offre">Résultats</th><th>Message</th><th>Statut</th><th>Date</th><th>Actions</th></tr>
        </thead>
        <tbody>
          @for (a of filtered(); track a.id) {
            <tr>
              <td>{{ a.id }}</td>
              <td><strong>{{ openingTitle(a.openingId) }}</strong></td>
              <td>@if (platform.profile(a.playerId); as url) { <a [href]="url">{{ platform.name(a.playerId) }}</a> } @else { {{ platform.name(a.playerId) }} }</td>
              <td class="nowrap">{{ results(a) }}</td>
              <td>{{ a.message }}</td>
              <td>
                <span class="badge" [class]="status[a.status].badge">{{ status[a.status].label }}</span>
              </td>
              <td class="nowrap">{{ a.createdAt.substring(0, 10) }}</td>
              <td>
                <div class="actions">
                  @if (canDecide(a)) {
                  <button class="btn btn-green btn-small" title="Accepter" [disabled]="a.status !== 'PENDING'" (click)="accept(a)">✔</button>
                  <button class="btn btn-orange btn-small" title="Refuser" [disabled]="a.status !== 'PENDING'" (click)="reject(a)">✖</button>
                  }
                  @if (isApplicant(a)) {
                  <button class="btn btn-blue btn-small" title="Retirer la candidature" [disabled]="a.status !== 'PENDING'" (click)="withdraw(a)">↩</button>
                  }
                  @if (canDecide(a)) { <button class="btn btn-red btn-small" title="Supprimer" (click)="remove(a)">🗑</button> }
                </div>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="8" class="empty">Aucune candidature trouvée</td></tr>
          }
        </tbody>
      </table>
    </div>

    @if (showModal()) {
      <div class="overlay" (click)="showModal.set(false)">
        <div class="modal" (click)="$event.stopPropagation()">
          <div class="modal-head">
            <h3>Postuler à une offre</h3>
            <button class="modal-close" (click)="showModal.set(false)">✕</button>
          </div>

          <div class="modal-body">
            @if (formError()) { <div class="error-box">{{ formError() }}</div> }

            <div class="form-grid">
              <div class="form-field full">
                <label>Offre <span class="req">*</span></label>
                <select [(ngModel)]="formOpeningId">
                  <option [ngValue]="null">-- Choisir une offre ouverte --</option>
                  @for (o of openOpenings(); track o.id) {
                    <option [ngValue]="o.id">{{ o.title }} - {{ game(o.gameId) }} (#{{ o.id }})</option>
                  }
                </select>
              </div>
              @if (!secured) {
              <div class="form-field full">
                <label>ID du joueur <span class="req">*</span></label>
                <input type="number" min="1" [(ngModel)]="formPlayerId" placeholder="Exemple : 7" />
              </div>
              }
              <div class="form-field full">
                <label>Message</label>
                <textarea [(ngModel)]="formMessage" placeholder="Présente-toi en quelques mots (facultatif)"></textarea>
              </div>
            </div>
          </div>

          <div class="modal-foot">
            <button class="btn btn-ghost" (click)="showModal.set(false)">Annuler</button>
            <button class="btn btn-primary" [disabled]="saving()" (click)="submit()">Postuler</button>
          </div>
        </div>
      </div>
    }
  `,
  styles: `
    .mine { display: flex; align-items: center; flex-wrap: wrap; gap: 10px 26px; margin-bottom: 18px; padding: 14px 22px; }
    .result { display: flex; align-items: center; gap: 10px; font-size: 14px; }
    .nowrap, .badge { white-space: nowrap; }
  `,
})
export class ApplicationsComponent implements OnInit {
  private service = inject(RecruitmentService);
  private route = inject(ActivatedRoute);
  platform = inject(PlatformService);

  secured = config.securityEnabled;
  who = computed(() => (this.secured ? this.platform.myName() : 'Admin'));

  game = gameName;
  status = STATUS;
  statuses = Object.keys(STATUS) as Application['status'][];
  me = myId();
  /** Résultats par joueur, tenus à jour à chaque match terminé. */
  stats = signal<Record<string, PlayerStats[]>>({});

  openings = signal<Opening[]>([]);
  applications = signal<Application[]>([]);
  error = signal('');
  info = signal('');

  fOpening = signal('');
  fStatus = signal('');
  search = signal('');

  openOpenings = computed(() => this.openings().filter((o) => o.status === 'OPEN' && (!this.secured || o.recruiterId !== myId())));

  filtered = computed(() => {
    const q = this.search().trim().toLowerCase();
    return this.applications().filter((a) =>
      (!this.fOpening() || a.openingId === +this.fOpening()) &&
      (!this.fStatus() || a.status === this.fStatus()) &&
      (!q || this.platform.name(a.playerId).toLowerCase().includes(q) || a.playerId === q || (a.message ?? '').toLowerCase().includes(q)),
    );
  });

  showModal = signal(false);
  saving = signal(false);
  formError = signal('');
  formOpeningId: number | null = null;
  formPlayerId: number | null = null;
  formMessage = '';

  ngOnInit(): void {
    const preset = this.route.snapshot.queryParamMap.get('openingId');
    if (preset) this.fOpening.set(preset);
    this.load();
    if (this.secured) this.loadStats([this.me]);
    if (this.route.snapshot.queryParamMap.has('postuler')) this.openApply();
  }

  load(): void {
    forkJoin({
      openings: this.service.getOpenings(),
      applications: this.service.getApplications(),
    }).subscribe({
      next: ({ openings, applications }) => {
        this.openings.set(openings);
        this.applications.set(applications);
        this.platform.load(applications.map((a) => a.playerId));
        this.loadStats(applications.map((a) => a.playerId));
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  private loadStats(ids: string[]): void {
    for (const id of new Set(ids)) {
      if (this.stats()[id]) continue;
      this.service.getPlayerStats(id).subscribe({ next: (s) => this.stats.update((all) => ({ ...all, [id]: s })), error: () => undefined });
    }
  }

  /** Résultats du joueur sur le jeu de l'offre. */
  results(a: Application): string {
    const gameId = this.openings().find((o) => o.id === a.openingId)?.gameId;
    const s = this.stats()[a.playerId]?.find((x) => x.gameId === gameId);
    return s ? `${s.elo ? `ELO ${s.elo} · ` : ''}${s.wins} V / ${s.losses} D` : 'Non classé';
  }

  canDecide(a: Application): boolean { return manages(this.openings().find((o) => o.id === a.openingId)); }
  isApplicant(a: Application): boolean { return !this.secured || a.playerId === myId(); }

  openingTitle(id: number): string {
    return this.openings().find((o) => o.id === id)?.title ?? 'Offre #' + id;
  }

  openApply(): void {
    this.formOpeningId = this.fOpening() ? +this.fOpening() : null;
    this.formPlayerId = null;
    this.formMessage = '';
    this.formError.set('');
    this.showModal.set(true);
  }

  submit(): void {
    if (this.formOpeningId === null || (!this.secured && this.formPlayerId === null)) {
      this.formError.set(this.secured ? 'Choisis une offre.' : "Choisis une offre et saisis l'ID du joueur.");
      return;
    }
    this.saving.set(true);
    this.service
      .apply({
        openingId: this.formOpeningId,
        ...(this.secured ? {} : { playerId: String(this.formPlayerId) }),
        message: this.formMessage.trim() || null,
      })
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.showModal.set(false);
          this.error.set('');
          this.info.set('Candidature envoyée.');
          this.load();
        },
        error: (e) => {
          this.saving.set(false);
          this.formError.set(errorMessage(e));
        },
      });
  }

  accept(a: Application): void { this.run(this.service.accept(a.id), 'Candidature acceptée.'); }
  reject(a: Application): void { this.run(this.service.reject(a.id), 'Candidature refusée.'); }
  withdraw(a: Application): void { this.run(this.service.withdraw(a.id), 'Candidature retirée.'); }

  remove(a: Application): void {
    if (!confirm('Supprimer la candidature #' + a.id + ' ?')) return;
    this.run(this.service.deleteApplication(a.id), 'Candidature supprimée.');
  }

  private run(obs: { subscribe: (o: any) => any }, okMessage: string): void {
    obs.subscribe({
      next: () => { this.error.set(''); this.info.set(okMessage); this.load(); },
      error: (e: any) => this.error.set(errorMessage(e)),
    });
  }
}
