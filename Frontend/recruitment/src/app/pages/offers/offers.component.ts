import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { of, switchMap } from 'rxjs';
import {
  GAMES, ORGANIZATIONS, REGIONS, Opening, OpeningRequest,
  errorMessage, gameArt, gameName, organizationName,
} from '../../models';
import { canRecruit, config, manages, myId } from '../../auth';
import { PlatformService, Tournament } from '../../platform.service';
import { RecruitmentService } from '../../recruitment.service';

interface OfferForm {
  organizationId: number;
  gameId: number;
  tournamentId: number | null;
  title: string;
  description: string;
  requiredRole: string;
  minElo: number | null;
  region: string;
  deadline: string;
  status: 'OPEN' | 'CLOSED';
}

function emptyForm(): OfferForm {
  return {
    organizationId: ORGANIZATIONS[0].id,
    gameId: GAMES[0].id,
    tournamentId: null,
    title: '',
    description: '',
    requiredRole: '',
    minElo: null,
    region: REGIONS[0],
    deadline: '',
    status: 'OPEN',
  };
}

@Component({
  selector: 'app-offers',
  imports: [FormsModule],
  template: `
    <div class="page-head">
      <div>
        <h1 class="page-title">Offres de recrutement</h1>
        <p class="page-sub">{{ canCreate ? 'Créer, modifier, fermer et supprimer les offres de recrutement.' : 'Les équipes recrutent : choisis une offre et postule.' }}</p>
      </div>
      <div class="admin">👤 {{ who() }}</div>
    </div>

    @if (error()) { <div class="error-box">{{ error() }}</div> }
    @if (info()) { <div class="ok-box">{{ info() }}</div> }

    <div class="panel">
      <div class="panel-head">
        <h3 class="section">Offres d'emploi</h3>
        @if (canCreate) { <button class="btn btn-primary" (click)="openCreate()">＋ Ajouter une offre</button> }
      </div>

      <div class="toolbar">
        <select [ngModel]="fGame()" (ngModelChange)="fGame.set($event)">
          <option value="">Tous les jeux</option>
          @for (g of games; track g.id) { <option [value]="g.id">{{ g.name }}</option> }
        </select>
        <select [ngModel]="fStatus()" (ngModelChange)="fStatus.set($event)">
          <option value="">Tous les statuts</option>
          <option value="OPEN">Ouvertes</option>
          <option value="CLOSED">Fermées</option>
        </select>
        <select [ngModel]="fOrg()" (ngModelChange)="fOrg.set($event)">
          <option value="">Toutes les organisations</option>
          @for (o of orgs; track o.id) { <option [value]="o.id">{{ o.name }}</option> }
        </select>
        <input class="grow" placeholder="🔍 Rechercher..." [ngModel]="search()" (ngModelChange)="search.set($event)" />
      </div>

      <table class="data">
        <thead>
          <tr>
            <th>Titre</th><th>Jeu</th><th>Organisation</th><th>Rôle</th>
            <th>ELO Min</th><th>Région</th><th>Date limite</th><th>Statut</th><th>Actions</th>
          </tr>
        </thead>
        <tbody>
          @for (o of filtered(); track o.id) {
            <tr>
              <td><strong>{{ o.title }}</strong>@if (o.recruiterId; as r) { <div class="by">par <a [href]="platform.profile(r)">{{ platform.name(r) }}</a></div> }
                @if (o.description) { <details class="desc"><summary>Description</summary>{{ o.description }}</details> }</td>
              <td><span class="gm">@if (cover(o.gameId); as src) { <img [src]="src" alt=""> }{{ game(o.gameId) }}</span></td>
              <td>{{ org(o.organizationId) }}</td>
              <td>{{ o.requiredRole }}</td>
              <td>{{ o.minElo }}</td>
              <td>{{ o.region }}</td>
              <td>{{ o.deadline }}</td>
              <td>
                <span class="badge" [class.badge-green]="o.status === 'OPEN'" [class.badge-red]="o.status === 'CLOSED'">{{ o.status === 'OPEN' ? 'Ouverte' : 'Fermée' }}</span>
              </td>
              <td>
                <div class="actions">
                  @if (manages(o)) {
                  <button class="btn btn-blue btn-small" title="Modifier" [disabled]="o.status === 'CLOSED'" (click)="openEdit(o)">✏️</button>
                  <button class="btn btn-orange btn-small" title="Fermer l'offre" [disabled]="o.status === 'CLOSED'" (click)="close(o)">🔒</button>
                  <button class="btn btn-red btn-small" title="Supprimer" (click)="remove(o)">🗑</button>
                  <button class="btn btn-primary btn-small" title="Voir les candidatures" (click)="viewApplications(o)">👁</button>
                  }
                  @if (secured && !mine(o)) {
                    <button class="btn btn-green btn-small" [disabled]="o.status === 'CLOSED'" (click)="apply(o)">Postuler</button>
                  }
                </div>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="9" class="empty">Aucune offre trouvée</td></tr>
          }
        </tbody>
      </table>
    </div>

    @if (showModal()) {
      <div class="overlay" (click)="closeModal()">
        <div class="modal" (click)="$event.stopPropagation()">
          <div class="modal-head">
            <h3>{{ editingId() ? "Modifier l'offre" : 'Créer une offre' }}</h3>
            <button class="modal-close" (click)="closeModal()">✕</button>
          </div>

          <div class="modal-body">
            @if (formError()) { <div class="error-box">{{ formError() }}</div> }

            <div class="form-grid">
              <div class="form-field">
                <label>Titre <span class="req">*</span></label>
                <input [(ngModel)]="form.title" placeholder="Exemple : Coach" />
              </div>
              <div class="form-field">
                <label>ELO Minimum <span class="req">*</span></label>
                <input type="number" min="0" [(ngModel)]="form.minElo" placeholder="Exemple : 1800" />
              </div>

              <div class="form-field">
                <label>Tournoi (match-tournament-service, optionnel)</label>
                @if (platform.sites) {
                  <select [(ngModel)]="form.tournamentId">
                    <option [ngValue]="null">Aucun</option>
                    @for (t of tournamentsOfGame(); track t.id) { <option [ngValue]="t.id">{{ t.name }}</option> }
                  </select>
                } @else {
                  <input type="number" min="1" [(ngModel)]="form.tournamentId" placeholder="Id du tournoi" />
                }
              </div>
              <div class="form-field">
                <label>Jeu <span class="req">*</span></label>
                <select [(ngModel)]="form.gameId" (ngModelChange)="gameChanged()">
                  @for (g of games; track g.id) { <option [ngValue]="g.id">{{ g.name }}</option> }
                </select>
              </div>
              <div class="form-field">
                <label>Région <span class="req">*</span></label>
                <select [(ngModel)]="form.region">
                  @for (r of regions; track r) { <option [ngValue]="r">{{ r }}</option> }
                </select>
              </div>

              <div class="form-field">
                <label>Rôle recherché <span class="req">*</span></label>
                <input [(ngModel)]="form.requiredRole" placeholder="Exemple : Mid Laner" />
              </div>
              <div class="form-field">
                <label>Date limite <span class="req">*</span></label>
                <input type="date" [(ngModel)]="form.deadline" />
              </div>

              <div class="form-field">
                <label>Organisation <span class="req">*</span></label>
                <select [(ngModel)]="form.organizationId">
                  @for (o of orgs; track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }
                </select>
              </div>
              <div class="form-field">
                <label>Statut</label>
                <div class="radio-row">
                  <label><input type="radio" name="status" value="OPEN" [(ngModel)]="form.status" /> Ouverte</label>
                  <label><input type="radio" name="status" value="CLOSED" [(ngModel)]="form.status" /> Fermée</label>
                </div>
              </div>

              <div class="form-field full">
                <label>Description</label>
                <textarea [(ngModel)]="form.description" placeholder="Détails de l'offre (facultatif)"></textarea>
              </div>
            </div>
          </div>

          <div class="modal-foot">
            <button class="btn btn-ghost" (click)="closeModal()">Annuler</button>
            <button class="btn btn-primary" [disabled]="saving()" (click)="save()">
              {{ editingId() ? 'Enregistrer' : 'Créer' }}
            </button>
          </div>
        </div>
      </div>
    }
  `,
  styles: [`.desc { margin-top: 6px; font-size: 13px; color: var(--muted); max-width: 320px; white-space: pre-line; } .desc summary { cursor: pointer; color: var(--accent2); }`],
})
export class OffersComponent implements OnInit {
  private service = inject(RecruitmentService);
  private router = inject(Router);
  platform = inject(PlatformService);

  secured = config.securityEnabled;
  canCreate = canRecruit();
  manages = manages;
  who = computed(() => (this.secured ? this.platform.myName() || 'Visiteur' : 'Admin'));
  private tournaments: Tournament[] = [];

  games = GAMES;
  cover = (id: number) => gameArt(id, 'coverUrl', config.sites?.tournaments);
  orgs = ORGANIZATIONS;
  regions = REGIONS;
  game = gameName;
  org = organizationName;

  openings = signal<Opening[]>([]);
  error = signal('');
  info = signal('');

  // filtres
  fGame = signal('');
  fStatus = signal('');
  fOrg = signal('');
  search = signal('');

  filtered = computed(() => {
    const q = this.search().trim().toLowerCase();
    return this.openings().filter((o) =>
      (!this.fGame() || o.gameId === +this.fGame()) &&
      (!this.fStatus() || o.status === this.fStatus()) &&
      (!this.fOrg() || o.organizationId === +this.fOrg()) &&
      (!q || [o.title, o.requiredRole, o.region].some((v) => (v ?? '').toLowerCase().includes(q))),
    );
  });

  // fenêtre modale
  showModal = signal(false);
  editingId = signal<number | null>(null);
  saving = signal(false);
  formError = signal('');
  form: OfferForm = emptyForm();

  ngOnInit(): void {
    this.load();
    if (this.canCreate) this.platform.tournaments().subscribe({ next: (t) => (this.tournaments = t), error: () => undefined });
  }

  mine(o: Opening): boolean { return !!o.recruiterId && o.recruiterId === myId(); }

  /** Tournois du jeu choisi ; celui déjà enregistré reste proposé même s'il est terminé. */
  tournamentsOfGame(): { id: number; name: string }[] {
    const list = this.tournaments.filter((t) => t.gameId === this.form.gameId);
    const current = this.form.tournamentId;
    return current && !this.tournaments.some((t) => t.id === current) ? [{ id: current, name: 'Tournoi #' + current }, ...list] : list;
  }

  /** Un tournoi porte sur un seul jeu : on l'oublie si le jeu change (liste de la plateforme seulement). */
  gameChanged(): void { if (this.platform.sites) this.form.tournamentId = null; }

  apply(o: Opening): void {
    this.router.navigate(['/candidatures'], { queryParams: { openingId: o.id, postuler: 1 } });
  }

  load(): void {
    this.service.getOpenings().subscribe({
      next: (list) => { this.openings.set(list); this.platform.load(list.map((o) => o.recruiterId)); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  openCreate(): void {
    this.form = emptyForm();
    this.editingId.set(null);
    this.formError.set('');
    this.showModal.set(true);
  }

  openEdit(o: Opening): void {
    this.form = {
      organizationId: o.organizationId,
      gameId: o.gameId,
      tournamentId: o.tournamentId,
      title: o.title,
      description: o.description ?? '',
      requiredRole: o.requiredRole ?? '',
      minElo: o.minElo,
      region: o.region ?? REGIONS[0],
      deadline: o.deadline ?? '',
      status: o.status,
    };
    this.editingId.set(o.id);
    this.formError.set('');
    this.showModal.set(true);
  }

  closeModal(): void {
    this.showModal.set(false);
  }

  save(): void {
    const f = this.form;
    if (!f.title.trim() || !f.requiredRole.trim() || f.minElo === null || !f.deadline) {
      this.formError.set('Remplis tous les champs obligatoires (*).');
      return;
    }
    const body: OpeningRequest = {
      organizationId: f.organizationId,
      gameId: f.gameId,
      tournamentId: f.tournamentId,
      title: f.title.trim(),
      description: f.description.trim() || null,
      requiredRole: f.requiredRole.trim(),
      minElo: f.minElo,
      region: f.region,
      deadline: f.deadline,
    };

    const id = this.editingId();
    const request$ = id ? this.service.updateOpening(id, body) : this.service.createOpening(body);

    this.saving.set(true);
    this.formError.set('');
    request$
      .pipe(switchMap((o) => (f.status === 'CLOSED' ? this.service.closeOpening(o.id) : of(o))))
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.showModal.set(false);
          this.error.set('');
          this.info.set(id ? 'Offre modifiée.' : 'Offre créée.');
          this.load();
        },
        error: (e) => {
          this.saving.set(false);
          this.formError.set(errorMessage(e));
        },
      });
  }

  close(o: Opening): void {
    this.service.closeOpening(o.id).subscribe({
      next: () => { this.error.set(''); this.info.set('Offre fermée.'); this.load(); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  remove(o: Opening): void {
    if (!confirm(`Supprimer l'offre « ${o.title} » et toutes ses candidatures ?`)) return;
    this.service.deleteOpening(o.id).subscribe({
      next: () => { this.error.set(''); this.info.set('Offre supprimée.'); this.load(); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  viewApplications(o: Opening): void {
    this.router.navigate(['/candidatures'], { queryParams: { openingId: o.id } });
  }
}
