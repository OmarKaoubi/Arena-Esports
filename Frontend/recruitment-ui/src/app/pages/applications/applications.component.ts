import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Application, ApplicationStatus, Opening, errorMessage, gameName } from '../../models';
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
      <div class="admin">👤 Admin</div>
    </div>

    @if (error()) { <div class="error-box">{{ error() }}</div> }
    @if (info()) { <div class="ok-box">{{ info() }}</div> }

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
          <option value="PENDING">PENDING</option>
          <option value="ACCEPTED">ACCEPTED</option>
          <option value="REJECTED">REJECTED</option>
          <option value="WITHDRAWN">WITHDRAWN</option>
        </select>
        <input class="grow" placeholder="🔍 Rechercher un joueur ou un message..." [ngModel]="search()" (ngModelChange)="search.set($event)" />
      </div>

      <table class="data">
        <thead>
          <tr><th>#</th><th>Offre</th><th>Joueur</th><th>Message</th><th>Statut</th><th>Date</th><th>Actions</th></tr>
        </thead>
        <tbody>
          @for (a of filtered(); track a.id) {
            <tr>
              <td>{{ a.id }}</td>
              <td><strong>{{ openingTitle(a.openingId) }}</strong></td>
              <td>Joueur #{{ a.playerId }}</td>
              <td>{{ a.message }}</td>
              <td>
                <span class="badge" [class]="badgeClass(a.status)">{{ a.status }}</span>
              </td>
              <td>{{ a.createdAt.substring(0, 10) }}</td>
              <td>
                <div class="actions">
                  <button class="btn btn-green btn-small" title="Accepter" [disabled]="a.status !== 'PENDING'" (click)="accept(a)">✔</button>
                  <button class="btn btn-orange btn-small" title="Refuser" [disabled]="a.status !== 'PENDING'" (click)="reject(a)">✖</button>
                  <button class="btn btn-blue btn-small" title="Retirer la candidature" [disabled]="a.status !== 'PENDING'" (click)="withdraw(a)">↩</button>
                  <button class="btn btn-red btn-small" title="Supprimer" (click)="remove(a)">🗑</button>
                </div>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="7" class="empty">Aucune candidature trouvée</td></tr>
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
              <div class="form-field full">
                <label>ID du joueur <span class="req">*</span></label>
                <input type="number" min="1" [(ngModel)]="formPlayerId" placeholder="Exemple : 7" />
              </div>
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
})
export class ApplicationsComponent implements OnInit {
  private service = inject(RecruitmentService);
  private route = inject(ActivatedRoute);

  game = gameName;

  openings = signal<Opening[]>([]);
  applications = signal<Application[]>([]);
  error = signal('');
  info = signal('');

  fOpening = signal('');
  fStatus = signal('');
  search = signal('');

  openOpenings = computed(() => this.openings().filter((o) => o.status === 'OPEN'));

  filtered = computed(() => {
    const q = this.search().trim().toLowerCase();
    return this.applications().filter((a) =>
      (!this.fOpening() || a.openingId === +this.fOpening()) &&
      (!this.fStatus() || a.status === this.fStatus()) &&
      (!q || String(a.playerId).includes(q) || (a.message ?? '').toLowerCase().includes(q)),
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
  }

  load(): void {
    forkJoin({
      openings: this.service.getOpenings(),
      applications: this.service.getApplications(),
    }).subscribe({
      next: ({ openings, applications }) => {
        this.openings.set(openings);
        this.applications.set(applications);
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  openingTitle(id: number): string {
    return this.openings().find((o) => o.id === id)?.title ?? 'Offre #' + id;
  }

  badgeClass(s: ApplicationStatus): string {
    switch (s) {
      case 'ACCEPTED': return 'badge-green';
      case 'REJECTED': return 'badge-red';
      case 'PENDING': return 'badge-orange';
      default: return 'badge-grey';
    }
  }

  openApply(): void {
    this.formOpeningId = this.fOpening() ? +this.fOpening() : null;
    this.formPlayerId = null;
    this.formMessage = '';
    this.formError.set('');
    this.showModal.set(true);
  }

  submit(): void {
    if (this.formOpeningId === null || this.formPlayerId === null) {
      this.formError.set("Choisis une offre et saisis l'ID du joueur.");
      return;
    }
    this.saving.set(true);
    this.service
      .apply({
        openingId: this.formOpeningId,
        playerId: this.formPlayerId,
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
