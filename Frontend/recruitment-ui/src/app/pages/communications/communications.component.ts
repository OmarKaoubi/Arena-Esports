import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  EventEntry,
  Opening,
  PartnerResult,
  PlayerStats,
  errorMessage,
  gameName,
} from '../../models';
import { RecruitmentService } from '../../recruitment.service';

@Component({
  selector: 'app-communications',
  imports: [FormsModule],
  template: `
    <div class="page-head">
      <div>
        <h1 class="page-title">Communications entre microservices</h1>
        <p class="page-sub">
          Synchrone (OpenFeign, via Eureka) et asynchrone (RabbitMQ) du microservice Recruitment.
        </p>
      </div>
    </div>

    @if (error()) {
      <div class="error-box">{{ error() }}</div>
    }

    <!-- ================= SYNCHRONE ================= -->
    <div class="panel">
      <h3 class="section">🔁 Synchrone — Recruitment appelle les autres services (Feign)</h3>
      <p class="page-sub">
        Choisis une offre : Recruitment interroge en direct ses 2 services partenaires : match-tournament et coaching.
        Un service arrêté apparaît « Indisponible » sans faire échouer l'appel.
      </p>
      <div class="sync-bar">
        <select [(ngModel)]="selectedOpening">
          <option [ngValue]="null">— Choisir une offre —</option>
          @for (o of openings(); track o.id) {
            <option [ngValue]="o.id">#{{ o.id }} · {{ o.title }} ({{ game(o.gameId) }})</option>
          }
        </select>
        <button class="btn btn-primary" (click)="queryPartners()" [disabled]="!selectedOpening || loadingSync()">
          {{ loadingSync() ? 'Appel en cours…' : 'Interroger les services' }}
        </button>
      </div>

      @if (partnerEntries().length) {
        <div class="partner-grid">
          @for (p of partnerEntries(); track p.key) {
            <div class="partner">
              <div class="partner-head">
                <strong>{{ p.value.service }}</strong>
                <span class="badge" [class.badge-green]="p.value.available" [class.badge-red]="!p.value.available">
                  {{ p.value.available ? 'Disponible' : 'Indisponible' }}
                </span>
              </div>
              <pre class="json">{{ pretty(p.value) }}</pre>
            </div>
          }
        </div>
      }
    </div>

    <!-- ================= ASYNCHRONE ================= -->
    <div class="panel">
      <h3 class="section">📨 Asynchrone — événements RabbitMQ (exchange esport.events)</h3>
      <p class="page-sub">
        Crée une offre, postule, accepte une candidature : les événements apparaissent ici
        (mise à jour automatique toutes les 3 secondes). Les événements des partenaires
        (<code>match.finished</code> de match-tournament, <code>coaching.*</code> de coaching) y apparaissent aussi quand leurs services tournent.
      </p>
      <table class="data">
        <thead>
          <tr><th>Heure</th><th>Sens</th><th>Routing key</th><th>Contenu</th></tr>
        </thead>
        <tbody>
          @for (e of events(); track $index) {
            <tr>
              <td>{{ time(e.at) }}</td>
              <td>
                <span class="badge" [class.badge-green]="e.direction === 'PUBLIE'" [class.badge-blue]="e.direction !== 'PUBLIE'">
                  {{ e.direction }}
                </span>
              </td>
              <td><code>{{ e.routingKey }}</code></td>
              <td class="payload">{{ e.payload }}</td>
            </tr>
          } @empty {
            <tr><td colspan="4" class="empty">Aucun événement pour le moment</td></tr>
          }
        </tbody>
      </table>
    </div>

    <div class="panel">
      <h3 class="section">🏆 Stats d'un joueur — alimentées par l'événement match.finished</h3>
      <div class="sync-bar">
        <input type="number" min="1" [(ngModel)]="statsPlayer" placeholder="Id du joueur" />
        <input type="number" min="1" [(ngModel)]="statsGame" placeholder="Id du jeu (optionnel)" />
        <button class="btn btn-primary" (click)="loadStats()" [disabled]="!statsPlayer">Afficher</button>
      </div>
      @if (statsLoaded()) {
        <table class="data">
          <thead>
            <tr><th>Joueur</th><th>Jeu</th><th>Matchs</th><th>Victoires</th><th>Défaites</th></tr>
          </thead>
          <tbody>
            @for (s of stats(); track s.gameId) {
              <tr>
                <td>#{{ s.playerId }}</td><td>{{ game(s.gameId) }}</td>
                <td>{{ s.matchesPlayed }}</td><td>{{ s.wins }}</td><td>{{ s.losses }}</td>
              </tr>
            } @empty {
              <tr><td colspan="5" class="empty">Aucun match reçu pour ce joueur</td></tr>
            }
          </tbody>
        </table>
      }
    </div>
  `,
  styles: [
    `
      .sync-bar { display: flex; gap: 10px; margin: 12px 0; flex-wrap: wrap; }
      .sync-bar select, .sync-bar input { min-width: 240px; }
      .partner-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 12px; }
      .partner { border: 1px solid rgba(255, 255, 255, 0.12); border-radius: 10px; padding: 12px; }
      .partner-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
      .json { margin: 0; font-size: 12px; white-space: pre-wrap; word-break: break-word; max-height: 160px; overflow: auto; }
      .payload { font-family: monospace; font-size: 12px; word-break: break-all; }
      .badge-blue { background: rgba(34, 211, 238, .12); color: var(--accent2); }
    `,
  ],
})
export class CommunicationsComponent implements OnInit, OnDestroy {
  private service = inject(RecruitmentService);
  private timer: ReturnType<typeof setInterval> | undefined;

  openings = signal<Opening[]>([]);
  events = signal<EventEntry[]>([]);
  partners = signal<Record<string, PartnerResult>>({});
  stats = signal<PlayerStats[]>([]);
  statsLoaded = signal(false);
  loadingSync = signal(false);
  error = signal('');

  selectedOpening: number | null = null;
  statsPlayer: number | null = null;
  statsGame: number | null = null;

  game = gameName;

  ngOnInit(): void {
    this.service.getOpenings().subscribe({
      next: (list) => this.openings.set(list),
      error: (e) => this.error.set(errorMessage(e)),
    });
    this.refreshEvents();
    this.timer = setInterval(() => this.refreshEvents(), 3000);
  }

  ngOnDestroy(): void {
    if (this.timer) {
      clearInterval(this.timer);
    }
  }

  partnerEntries(): { key: string; value: PartnerResult }[] {
    return Object.entries(this.partners()).map(([key, value]) => ({ key, value }));
  }

  queryPartners(): void {
    if (!this.selectedOpening) {
      return;
    }
    this.loadingSync.set(true);
    this.service.getEcosystem(this.selectedOpening).subscribe({
      next: (result) => {
        this.partners.set(result);
        this.loadingSync.set(false);
        this.error.set('');
      },
      error: (e) => {
        this.loadingSync.set(false);
        this.error.set(errorMessage(e));
      },
    });
  }

  loadStats(): void {
    if (!this.statsPlayer) {
      return;
    }
    this.service.getPlayerStats(this.statsPlayer, this.statsGame).subscribe({
      next: (list) => {
        this.stats.set(list);
        this.statsLoaded.set(true);
        this.error.set('');
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  private refreshEvents(): void {
    this.service.getEvents().subscribe({
      next: (list) => this.events.set(list),
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  pretty(value: PartnerResult): string {
    return JSON.stringify({ data: value.data, reason: value.reason }, null, 2);
  }

  time(iso: string): string {
    return new Date(iso).toLocaleTimeString();
  }
}
