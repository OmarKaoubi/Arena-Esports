import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CoachingService, errorMessage } from './coaching.service';
import { Offer, Slot } from './coaching.models';
import { LEVELS } from './levels';
import { auth } from '../auth/keycloak';
import { PlatformService } from './platform.service';

@Component({
  selector: 'app-offers',
  imports: [DatePipe, RouterLink],
  host: { '(document:keydown.escape)': 'close()' },
  template: `
    <section class="hero art">
      @if (heroGame(); as id) { @if (platform.art(id); as src) { <img [src]="src" (error)="platform.artFailed($event, id)" alt=""> } }
      <div>
        <h1>Progresse avec un coach</h1>
        @if (platform.sites) {
          <p>{{ displayName() }}, choisis ton jeu, réserve un créneau et règle ta séance en ligne.
             Tu es prévenu dans NexusPlay dès que le coach confirme.</p>
        } @else {
          <p>Trouve un coach, réserve un créneau et paie en ligne. Chaque réservation vérifie ton
             portefeuille, ta réduction d'organisation et crée le paiement Stripe en temps réel.</p>
        }
        <div class="hero-actions">
          <a class="btn primary" href="#offres">Voir les offres</a>
          @if (auth.hasRole('PLAYER')) { <a class="btn" routerLink="/mes-reservations">Mes réservations</a> }
          @if (auth.hasRole('COACH')) { <a class="btn" routerLink="/coach">Espace coach</a> }
          @if (!auth.isLoggedIn()) { <button class="btn" (click)="auth.login()">Connexion</button> }
        </div>
      </div>
    </section>

    <!-- Les 4 cartes de statistiques sont CLIQUABLES -->
    <div class="stats">
      <div class="stat clickable" role="button" tabindex="0" title="Voir toutes les offres"
           [class.active]="!filterCoach() && filterGame() === null && !sortByPrice()"
           (click)="showAll()" (keydown.enter)="showAll()">
        <div class="stat-ico violet">🎯</div>
        <div><div class="stat-value">{{ offers().length }}</div><div class="stat-label">Offres actives</div></div>
      </div>
      <div class="stat clickable" role="button" tabindex="0" title="Filtrer par coach"
           [class.active]="panel() === 'coach' || !!filterCoach()"
           (click)="togglePanel('coach')" (keydown.enter)="togglePanel('coach')">
        <div class="stat-ico cyan">🧑‍🏫</div>
        <div><div class="stat-value">{{ coaches().length }}</div><div class="stat-label">Coachs ▾</div></div>
      </div>
      <div class="stat clickable" role="button" tabindex="0" title="Filtrer par jeu"
           [class.active]="panel() === 'game' || filterGame() !== null"
           (click)="togglePanel('game')" (keydown.enter)="togglePanel('game')">
        <div class="stat-ico green">🎮</div>
        <div><div class="stat-value">{{ games().length }}</div><div class="stat-label">Jeux couverts ▾</div></div>
      </div>
      <div class="stat clickable" role="button" tabindex="0" title="Trier par prix croissant"
           [class.active]="sortByPrice()"
           (click)="toggleSort()" (keydown.enter)="toggleSort()">
        <div class="stat-ico red">💶</div>
        <div><div class="stat-value">{{ minPrice() }}</div>
          <div class="stat-label">{{ sortByPrice() ? 'Trié : prix croissant ✓' : 'Prix à partir de' }}</div></div>
      </div>
    </div>

    <!-- Choix d'un coach ou d'un jeu -->
    @if (panel() === 'coach') {
      <div class="filter-panel">
        <span class="muted">Choisis un coach :</span>
        @for (c of coaches(); track c.id) {
          <button class="chip" [class.on]="filterCoach() === c.id" (click)="pickCoach(c.id)">{{ c.label }}</button>
        }
      </div>
    }
    @if (panel() === 'game') {
      <div class="filter-panel">
        <span class="muted">Choisis un jeu :</span>
        @for (g of games(); track g.id) {
          <button class="chip" [class.on]="filterGame() === g.id" (click)="pickGame(g.id)">{{ g.label }}</button>
        }
      </div>
    }

    @if (error() && !selected()) { <div class="alert error">❌ {{ error() }}</div> }

    <div class="section-title" id="offres"><h2>Offres de coaching</h2></div>

    <!-- Rappel du filtre actif -->
    @if (filterLabel()) {
      <div class="filter-bar">
        <span>Filtre : <strong>{{ filterLabel() }}</strong> · {{ visibleOffers().length }} offre(s)</span>
        <button class="btn" (click)="showAll()">✖ Tout afficher</button>
      </div>
    }
    <div class="grid">
      @for (o of visibleOffers(); track o.id) {
        <div class="card offer" [style.--accent-game]="platform.game(o.gameId)?.accent">
          @if (platform.art(o.gameId); as src) { <img class="shot" [src]="src" (error)="platform.artFailed($event, o.gameId)" alt="" loading="lazy"> }
          <div class="body">
            @if (platform.sites) { <span class="game">{{ platform.gameName(o.gameId) }}</span> }
            <h3>{{ o.title }}</h3>
            <p class="muted">Avec @if (platform.name(o.coachId); as coach) { <a [href]="platform.profile(o.coachId)">{{ coach }}</a> } @else { {{ coachLabel(o.coachId) }} }</p>
            <p class="muted">{{ o.description }}</p>
            <div class="meta"><strong>{{ o.price }} €</strong> <span class="tag">{{ levels[o.level] ?? o.level }}</span> {{ o.durationMinutes }} min</div>
            <button class="btn primary" (click)="choose(o)">Voir les créneaux</button>
          </div>
        </div>
      } @empty {
        @if (offers().length) {
          <p class="muted">Aucune offre pour ce filtre.</p>
        } @else {
          <p class="muted">Aucune offre pour le moment (un coach doit en créer une dans « Espace coach »).</p>
        }
      }
    </div>

    @if (selected(); as o) {
      <!-- Fenêtre : les créneaux s'ouvrent là où on a cliqué, pas en bas de la page -->
      <div class="modal-backdrop" (click)="close()">
      <div class="card modal slots" role="dialog" aria-modal="true" [attr.aria-label]="'Créneaux : ' + o.title" (click)="$event.stopPropagation()">
        <div class="card-head">
          <h2>{{ o.title }}</h2>
          <button class="btn sm" aria-label="Fermer" (click)="close()">✖</button>
        </div>
        <p class="muted">Avec {{ coachLabel(o.coachId) }} · {{ o.durationMinutes }} min · {{ o.price }} €</p>
        @if (message()) { <div class="alert success">{{ message() }} <a routerLink="/mes-reservations">Payer maintenant →</a></div> }
        @if (error()) { <div class="alert error">❌ {{ error() }}</div> }
        <div class="slot-legend">
          <span class="dot free"></span> {{ freeCount() }} libre(s)
          <span class="dot taken"></span> {{ takenCount() }} occupé(s)
        </div>
        <div class="slot-list">
        @for (s of slots(); track s.id) {
          <div class="slot-row" [class.free]="!s.booked" [class.taken]="s.booked">
            <span class="slot-date">{{ s.startAt | date: 'EEEE dd/MM/yyyy HH:mm' }} → {{ s.endAt | date: 'HH:mm' }}</span>

            @if (s.booked) {
              <span class="slot-badge taken">🔒 Occupé</span>
            } @else {
              <span class="slot-badge free">✅ Libre</span>
              @if (auth.hasRole('PLAYER')) {
                <button class="btn primary" [disabled]="loading()" (click)="book(o, s)">
                  {{ loading() ? 'Réservation…' : 'Réserver' }}
                </button>
              } @else if (!auth.isLoggedIn()) {
                <button class="btn" (click)="auth.login()">Se connecter pour réserver</button>
              }
            }
          </div>
        } @empty {
          <p class="muted">{{ searching() ? 'Chargement des créneaux…' : 'Aucun créneau à venir pour ce coach.' }}</p>
        }
        </div>
      </div>
      </div>
    }
  `,
  styles: [`
    /* Cartes cliquables + filtres */
    .stat.clickable { cursor: pointer; transition: transform .15s, border-color .15s, box-shadow .15s; }
    .stat.clickable:hover { transform: translateY(-2px); border-color: rgba(99,102,241,.6); }
    .stat.clickable.active { border-color: #6366f1; box-shadow: 0 0 0 1px #6366f1 inset; }
    .filter-panel { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin: 4px 0 16px; }
    .chip { background: #151a24; color: #e5e7eb; border: 1px solid #2a3142; border-radius: 999px;
            padding: 6px 14px; cursor: pointer; font: inherit; }
    .chip:hover { border-color: #6366f1; }
    .chip.on { background: rgba(99,102,241,.2); border-color: #6366f1; color: #c7d2fe; }
    .filter-bar { display: flex; justify-content: space-between; align-items: center; gap: 12px;
                  background: rgba(99,102,241,.1); border: 1px solid rgba(99,102,241,.35);
                  border-radius: 10px; padding: 10px 14px; margin-bottom: 14px; }
    .offer-meta { font-size: 13px; color: #8a93a6; margin: 4px 0; }

    /* Créneaux libres / occupés */
    .slots { width: min(640px, 94vw); box-sizing: border-box; max-height: 88vh; display: flex; flex-direction: column; }
    .slots p { margin: 0 0 10px; }
    .slot-list { overflow-y: auto; min-height: 90px; padding-right: 4px; }
    @media (max-width: 560px) { .slot-row { flex-wrap: wrap; } .slot-date { flex-basis: 100%; } }
    .slot-legend { display: flex; align-items: center; gap: 8px; color: #8a93a6; font-size: 13px; margin: 4px 0 14px; }
    .dot { width: 10px; height: 10px; border-radius: 50%; display: inline-block; margin-left: 10px; }
    .dot.free { background: #22c55e; }
    .dot.taken { background: #ef4444; }
    .slot-row { display: flex; align-items: center; gap: 12px; padding: 12px 14px; border-radius: 10px;
                margin-bottom: 8px; border: 1px solid transparent; }
    .slot-row.free { background: rgba(34,197,94,.08); border-color: rgba(34,197,94,.35); }
    .slot-row.taken { background: rgba(239,68,68,.06); border-color: rgba(239,68,68,.25); opacity: .6; }
    .slot-date { flex: 1; text-transform: capitalize; }
    .slot-row.taken .slot-date { text-decoration: line-through; }
    .slot-badge { font-size: 12px; font-weight: 700; padding: 4px 10px; border-radius: 999px; }
    .slot-badge.free { background: rgba(34,197,94,.15); color: #4ade80; }
    .slot-badge.taken { background: rgba(239,68,68,.15); color: #f87171; }
  `],
})
export class OffersPage {
  private readonly api = inject(CoachingService);
  protected readonly auth = auth;
  protected readonly platform = inject(PlatformService);

  protected readonly offers = signal<Offer[]>([]);
  protected readonly slots = signal<Slot[]>([]);
  protected readonly selected = signal<Offer | null>(null);
  protected readonly message = signal('');
  protected readonly error = signal('');
  protected readonly loading = signal(false);
  protected readonly searching = signal(false);

  // Lien venant d'un autre site : /?coach=<id> (profil NexusPlay) ou /?jeu=<n> (Smart Training)
  private readonly query = new URLSearchParams(location.search);
  protected readonly levels = LEVELS;

  // État des filtres
  protected readonly panel = signal<'coach' | 'game' | null>(null);
  protected readonly filterCoach = signal<string | null>(this.query.get('coach'));
  protected readonly filterGame = signal<number | null>(Number(this.query.get('jeu')) || null);
  protected readonly sortByPrice = signal(false);

  // Nom du profil NexusPlay, sinon nom du compte enregistré avec l'offre, sinon « Coach 1 »
  protected readonly coaches = computed(() =>
    [...new Set(this.offers().map((o) => o.coachId))].map((id, i) => ({
      id,
      label: this.platform.name(id) || this.offers().find((o) => o.coachId === id)?.coachName || `Coach ${i + 1}`,
    })));
  protected readonly games = computed(() =>
    [...new Set(this.offers().map((o) => o.gameId))].sort((a, b) => a - b).map((id) => ({ id, label: this.platform.gameName(id) })));
  protected readonly heroGame = computed(() => this.filterGame() ?? this.offers()[0]?.gameId ?? this.platform.games()[0]?.id);

  // Offres affichées après filtre et tri
  protected readonly visibleOffers = computed(() => {
    let list = this.offers();
    const coach = this.filterCoach();
    const game = this.filterGame();
    if (coach) list = list.filter((o) => o.coachId === coach);
    if (game !== null) list = list.filter((o) => o.gameId === game);
    if (this.sortByPrice()) list = [...list].sort((a, b) => a.price - b.price);
    return list;
  });

  // Texte du filtre actif (vide = aucun filtre)
  protected readonly filterLabel = computed(() => {
    const parts: string[] = [];
    const coach = this.filterCoach();
    const game = this.filterGame();
    if (coach) parts.push(this.coachLabel(coach));
    if (game !== null) parts.push(this.gameLabel(game));
    if (this.sortByPrice()) parts.push('prix croissant');
    return parts.join(' · ');
  });

  protected readonly minPrice = computed(() => {
    const prices = this.offers().map((o) => o.price);
    return prices.length ? `${Math.min(...prices)} €` : '—';
  });

  protected readonly freeCount = computed(() => this.slots().filter((s) => !s.booked).length);
  protected readonly takenCount = computed(() => this.slots().filter((s) => s.booked).length);

  protected displayName(): string {
    if (this.platform.myName()) return this.platform.myName();
    const name = auth.username();
    return name ? name.charAt(0).toUpperCase() + name.slice(1) : 'Visiteur';
  }

  constructor() {
    this.api.offers().subscribe({
      next: (list) => { this.offers.set(list.filter((o) => o.active)); this.platform.load(list.map((o) => o.coachId)); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  // ---------- Actions des cartes ----------
  protected coachLabel(id: string): string {
    return this.coaches().find((c) => c.id === id)?.label ?? (this.platform.name(id) || 'Coach');
  }

  protected gameLabel(id: number): string {
    return this.platform.gameName(id);
  }

  showAll() {
    this.filterCoach.set(null);
    this.filterGame.set(null);
    this.sortByPrice.set(false);
    this.panel.set(null);
    this.scrollToOffers();
  }

  togglePanel(p: 'coach' | 'game') {
    this.panel.set(this.panel() === p ? null : p);
  }

  pickCoach(id: string) {
    this.filterCoach.set(this.filterCoach() === id ? null : id);   // re-cliquer = enlever le filtre
    this.scrollToOffers();
  }

  pickGame(id: number) {
    this.filterGame.set(this.filterGame() === id ? null : id);
    this.scrollToOffers();
  }

  toggleSort() {
    this.sortByPrice.set(!this.sortByPrice());
    this.scrollToOffers();
  }

  private scrollToOffers() {
    document.getElementById('offres')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  // ---------- Créneaux et réservation ----------
  choose(o: Offer) {
    this.message.set(''); this.error.set('');
    this.slots.set([]);
    this.selected.set(o);
    this.loadSlots(o);
  }

  close() { if (!this.loading()) this.selected.set(null); }

  private loadSlots(o: Offer) {
    this.searching.set(true);
    this.api.schedule(o.coachId).subscribe({
      next: (s) => { if (this.selected() === o) this.slots.set(s); this.searching.set(false); },
      error: (e) => { this.error.set(errorMessage(e)); this.searching.set(false); },
    });
  }

  book(o: Offer, s: Slot) {
    this.message.set(''); this.error.set(''); this.loading.set(true);
    // Côté serveur : coaching → recruitment (réduction) → wallet (solde) → Stripe (PaymentIntent) → RabbitMQ
    this.api.book(o.id, s.id).subscribe({
      next: (b) => {
        this.message.set(`✅ Réservation n°${b.id} créée — prix : ${b.price} € (à payer).`);
        this.loading.set(false);
        this.loadSlots(o);
      },
      error: (e) => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }
}
