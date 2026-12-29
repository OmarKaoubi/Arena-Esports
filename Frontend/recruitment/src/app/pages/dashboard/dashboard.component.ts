import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { forkJoin, of } from 'rxjs';
import { canRecruit, config, loggedIn } from '../../auth';
import { PlatformService } from '../../platform.service';
import { Application, Opening, errorMessage, gameArt, gameName, organizationName } from '../../models';
import { RecruitmentService } from '../../recruitment.service';

@Component({
  selector: 'app-dashboard',
  template: `
    <header class="banner">
      @if (art(latest()[0]?.gameId ?? 1, 'backgroundUrl'); as src) { <img [src]="src" alt=""> }
      <h1>Rejoins une équipe</h1>
      <p>{{ who() }}, les organisations recrutent par jeu, par rôle et par niveau. Ton classement ELO NexusPlay accompagne ta candidature.</p>
    </header>

    @if (error()) {
      <div class="error-box">{{ error() }}</div>
    }

    <div class="cards">
      <div class="card c-purple">
        <div class="ico">💼</div>
        <div><div class="num">{{ totalOffers() }}</div><div class="lbl">Offres publiées</div></div>
      </div>
      <div class="card c-green">
        <div class="ico">✅</div>
        <div><div class="num">{{ openOffers() }}</div><div class="lbl">Offres ouvertes</div></div>
      </div>
      <div class="card c-blue">
        <div class="ico">👥</div>
        <div><div class="num">{{ totalApplications() }}</div><div class="lbl">{{ applicationsLabel }}</div></div>
      </div>
      <div class="card c-orange">
        <div class="ico">🏆</div>
        <div><div class="num">{{ accepted() }}</div><div class="lbl">Acceptées</div></div>
      </div>
    </div>

    <div class="panel">
      <h3 class="section" style="margin-bottom:14px">Dernières offres</h3>
      <table class="data">
        <thead>
          <tr><th>Titre</th><th>Jeu</th><th>Organisation</th><th>Rôle</th><th>ELO Min</th><th>Région</th><th>Statut</th></tr>
        </thead>
        <tbody>
          @for (o of latest(); track o.id) {
            <tr>
              <td><strong>{{ o.title }}</strong></td>
              <td><span class="gm">@if (art(o.gameId, 'coverUrl'); as src) { <img [src]="src" alt=""> }{{ game(o.gameId) }}</span></td>
              <td>{{ org(o.organizationId) }}</td>
              <td>{{ o.requiredRole }}</td>
              <td>{{ o.minElo }}</td>
              <td>{{ o.region }}</td>
              <td>
                <span class="badge" [class.badge-green]="o.status === 'OPEN'" [class.badge-red]="o.status === 'CLOSED'">{{ o.status === 'OPEN' ? 'Ouverte' : 'Fermée' }}</span>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="7" class="empty">Aucune offre pour le moment</td></tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: `
    .cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
    .card { display: flex; align-items: center; gap: 16px; padding: 20px; border-radius: 16px; background: var(--panel); border: 1px solid var(--border); }
    .ico { width: 52px; height: 52px; border-radius: 14px; display: grid; place-items: center; font-size: 24px; flex-shrink: 0; }
    .num { font: 700 32px 'Rajdhani', sans-serif; line-height: 1; }
    .lbl { font-size: 14px; color: var(--muted); margin-top: 4px; }
    .c-purple .ico { background: rgba(109, 108, 246, .18); }
    .c-green .ico { background: rgba(34, 224, 138, .15); }
    .c-blue .ico { background: rgba(34, 211, 238, .15); }
    .c-orange .ico { background: rgba(251, 191, 36, .15); }
    @media (max-width: 900px) { .cards { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; } .card { padding: 14px; gap: 10px; } }
  `,
})
export class DashboardComponent implements OnInit {
  private service = inject(RecruitmentService);
  private platform = inject(PlatformService);
  who = computed(() => (config.securityEnabled ? this.platform.myName() || 'Visiteur' : 'Admin'));
  /** Le service ne renvoie que les candidatures qui me concernent. */
  applicationsLabel = !config.securityEnabled ? 'Candidatures' : canRecruit() ? 'Candidatures suivies' : 'Mes candidatures';

  openings = signal<Opening[]>([]);
  applications = signal<Application[]>([]);
  error = signal('');

  totalOffers = computed(() => this.openings().length);
  openOffers = computed(() => this.openings().filter((o) => o.status === 'OPEN').length);
  totalApplications = computed(() => this.applications().length);
  accepted = computed(() => this.applications().filter((a) => a.status === 'ACCEPTED').length);
  latest = computed(() => [...this.openings()].reverse().slice(0, 5));

  game = gameName;
  art = (id: number, kind: 'coverUrl' | 'backgroundUrl') => gameArt(id, kind, config.sites?.tournaments);
  org = organizationName;

  ngOnInit(): void {
    forkJoin({
      openings: this.service.getOpenings(),
      // visiteur : les offres seulement
      applications: loggedIn() ? this.service.getApplications() : of([]),
    }).subscribe({
      next: ({ openings, applications }) => {
        this.openings.set(openings);
        this.applications.set(applications);
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }
}
