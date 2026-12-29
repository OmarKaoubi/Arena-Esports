import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CoachingService, errorMessage } from './coaching.service';
import { Booking, Offer, Slot } from './coaching.models';
import { LEVELS } from './levels';
import { auth } from '../auth/keycloak';
import { PlatformService } from './platform.service';

type BookingFilter = 'all' | 'toConfirm' | 'confirmed' | 'paid';

@Component({
  selector: 'app-coach',
  imports: [DatePipe, DecimalPipe, FormsModule],
  template: `
    <!-- ===== Bannière ===== -->
    <section class="hero">
      <div>
        <span class="eyebrow">● ESPACE COACH</span>
        <h1>Bienvenue, <span class="accent">{{ displayName() }}</span></h1>
        <p>Gère tes offres et tes créneaux, confirme les réservations payées et suis les avis de tes joueurs.</p>
        <div class="hero-actions">
          <button class="btn primary" (click)="showOfferForm.set(true)">＋ Nouvelle offre</button>
          <button class="btn" (click)="showSlotForm.set(true)">＋ Nouveau créneau</button>
        </div>
      </div>
      <div class="hero-logo"><span>C</span></div>
    </section>

    <!-- ===== Statistiques (⬇️ MODIFIÉ : cliquables) ===== -->
    <div class="stats">
      <div class="stat clickable" role="button" tabindex="0" title="Toutes les réservations"
           [class.active]="filter() === 'all'" (click)="setFilter('all')" (keydown.enter)="setFilter('all')">
        <div class="stat-ico violet">📋</div>
        <div><div class="stat-value">{{ activeBookings().length }}</div><div class="stat-label">Réservations</div></div>
      </div>
      <div class="stat clickable" role="button" tabindex="0" title="Payées, à confirmer"
           [class.active]="filter() === 'toConfirm'" (click)="setFilter('toConfirm')" (keydown.enter)="setFilter('toConfirm')">
        <div class="stat-ico amber">⏳</div>
        <div><div class="stat-value">{{ toConfirm() }}</div><div class="stat-label">À confirmer</div></div>
      </div>
      <div class="stat clickable" role="button" tabindex="0" title="Séances confirmées"
           [class.active]="filter() === 'confirmed'" (click)="setFilter('confirmed')" (keydown.enter)="setFilter('confirmed')">
        <div class="stat-ico green">✅</div>
        <div><div class="stat-value">{{ confirmed() }}</div><div class="stat-label">Confirmées</div></div>
      </div>
      <div class="stat clickable" role="button" tabindex="0" title="Réservations payées"
           [class.active]="filter() === 'paid'" (click)="setFilter('paid')" (keydown.enter)="setFilter('paid')">
        <div class="stat-ico cyan">💶</div>
        <div><div class="stat-value">{{ revenue() | number: '1.0-2' }} €</div><div class="stat-label">Revenus encaissés</div></div>
      </div>
      <div class="stat clickable" role="button" tabindex="0" title="Voir les avis"
           (click)="scrollTo('avis')" (keydown.enter)="scrollTo('avis')">
        <div class="stat-ico red">⭐</div>
        <div><div class="stat-value">{{ feedbackCount() ? (average() | number: '1.1-1') : '—' }}</div><div class="stat-label">Note moyenne</div></div>
      </div>
    </div>

    @if (message()) { <div class="alert success">{{ message() }}</div> }
    @if (error()) { <div class="alert error">❌ {{ error() }}</div> }

    <!-- ===== Réservations reçues ===== -->
    <div class="section-title" id="reservations"><h2>📋 Réservations reçues</h2></div>
    @if (filter() !== 'all') {
      <div class="filter-bar">
        <span>Filtre : <strong>{{ filterLabel() }}</strong> · {{ visibleBookings().length }} réservation(s)</span>
        <button class="btn" (click)="setFilter('all')">✖ Tout afficher</button>
      </div>
    }
    <table>
      <thead><tr><th>N°</th><th>Offre</th><th>Date</th><th>Prix</th><th>Statut</th><th>Paiement</th><th></th></tr></thead>
      <tbody>
        @for (b of visibleBookings(); track b.id) {
          <tr>
            <td>#{{ b.id }}</td>
            <td>{{ b.offerTitle }}
              @if (platform.name(b.playerId); as player) { <br /><a class="muted" [href]="platform.profile(b.playerId)">{{ player }}</a> }</td>
            <td>{{ b.startAt | date: 'dd/MM/yyyy HH:mm' }}</td>
            <td>{{ b.price }} €</td>
            <td><span class="status {{ b.status }}">{{ b.status }}</span></td>
            <td><span class="status {{ b.paymentStatus }}">{{ b.paymentStatus }}</span></td>
            <td class="actions">
              @if (b.status === 'PENDING' && b.paymentStatus === 'PAID') {
                <button class="btn primary" [disabled]="busy() === b.id" (click)="confirm(b)">Confirmer</button>
              }
              @if (b.status === 'PENDING' && b.paymentStatus !== 'PAID') { <span class="muted">En attente du paiement</span> }
              @if (b.status === 'CONFIRMED') {
                <button class="btn" [disabled]="busy() === b.id" (click)="complete(b)">Terminer</button>
              }
            </td>
          </tr>
        } @empty {
          <tr><td colspan="7" class="muted">
            {{ filter() === 'all' ? 'Aucune réservation reçue pour le moment.' : 'Aucune réservation pour ce filtre.' }}
          </td></tr>
        }
      </tbody>
    </table>

    <!-- ===== Mes offres + Mes créneaux ===== -->
    <div class="two-cols" style="margin-top: 28px">
      <div class="card">
        <div class="card-head">
          <h2>🎮 Mes offres</h2>
          <button class="btn primary sm" (click)="showOfferForm.set(true)">＋ Ajouter</button>
        </div>
        @for (o of myOffers(); track o.id) {
          <div class="list-item">
            <div>
              <div class="title">{{ o.title }}</div>
              <div class="sub">{{ o.description }}</div>
            </div>
            <div style="text-align: right">
              <span class="tag">{{ levels[o.level] ?? o.level }}</span>
              <div class="sub">{{ o.durationMinutes }} min · <strong>{{ o.price }} €</strong></div>
            </div>
          </div>
        } @empty {
          <p class="muted">Tu n'as pas encore d'offre.</p>
        }
      </div>

      <div class="card">
        <div class="card-head">
          <h2>📅 Mes créneaux</h2>
          <button class="btn primary sm" (click)="showSlotForm.set(true)">＋ Ajouter</button>
        </div>
        <!-- ⬇️ MODIFIÉ : tous les créneaux à venir (libres + réservés) en une seule source -->
        @for (s of timeline(); track s.id) {
          <div class="list-item">
            <div>
              <div class="title">{{ s.start | date: 'EEEE dd/MM/yyyy' }}</div>
              <div class="sub">{{ s.start | date: 'HH:mm' }} → {{ s.end | date: 'HH:mm' }} · {{ s.label }}</div>
            </div>
            <span class="pill" [class.free]="!s.booked" [class.taken]="s.booked">{{ s.booked ? 'Réservé' : 'Libre' }}</span>
          </div>
        } @empty {
          <p class="muted">Aucun créneau à venir. Ajoute tes disponibilités !</p>
        }
      </div>
    </div>

    <!-- ===== Avis des joueurs ===== -->
    <div class="card" id="avis">
      <div class="card-head"><h2>⭐ Avis des joueurs</h2></div>
      @if (feedbackCount()) {
        <div class="rating-big">
          <div class="score accent">{{ average() | number: '1.1-1' }}</div>
          <div>
            <div class="stars">{{ stars(average()) }}</div>
            <div class="muted">{{ feedbackCount() }} avis</div>
          </div>
        </div>
        @for (f of feedbacks(); track $index) {
          <div class="list-item">
            <div>
              <!-- ⬇️ MODIFIÉ : nom du joueur qui a laissé l'avis -->
              <div class="review-head">
                <span class="player">{{ platform.name(f.playerId) || f.playerName || 'Joueur' }}</span>
                <span class="stars">{{ stars(f.rating) }}</span>
              </div>
              <div class="sub">{{ f.comment || '(sans commentaire)' }}</div>
            </div>
            <span class="muted">{{ f.createdAt | date: 'dd/MM/yyyy' }}</span>
          </div>
        }
      } @else {
        <p class="muted">Aucun avis pour le moment. Les joueurs peuvent noter une séance une fois qu'elle est terminée (COMPLETED).</p>
      }
    </div>

    <!-- ===== Pop-up : nouvelle offre ===== -->
    @if (showOfferForm()) {
      <div class="modal-backdrop" (click)="showOfferForm.set(false)">
        <form class="card modal" (click)="$event.stopPropagation()" (ngSubmit)="createOffer()">
          <h2>🎮 Nouvelle offre</h2>
          <label>Titre <input name="title" [(ngModel)]="offer.title" required /></label>
          <label>Description <input name="description" [(ngModel)]="offer.description" /></label>
          <div class="two-cols">
            <label>Jeu
              @if (platform.games().length) {
                <select name="gameId" [(ngModel)]="offer.gameId">@for (g of platform.games(); track g.id) { <option [ngValue]="g.id">{{ g.name }}</option> }</select>
              } @else { <input name="gameId" type="number" [(ngModel)]="offer.gameId" /> }
            </label>
            <label>Niveau
              <select name="level" [(ngModel)]="offer.level">
                <option value="BEGINNER">Débutant</option><option value="INTERMEDIATE">Intermédiaire</option><option value="ADVANCED">Avancé</option>
              </select>
            </label>
            <label>Prix (€) <input name="price" type="number" step="0.01" [(ngModel)]="offer.price" /></label>
            <label>Durée (min) <input name="durationMinutes" type="number" [(ngModel)]="offer.durationMinutes" /></label>
          </div>
          <div class="modal-actions">
            <button type="button" class="btn" (click)="showOfferForm.set(false)">Annuler</button>
            <button type="submit" class="btn primary">Créer l'offre</button>
          </div>
        </form>
      </div>
    }

    <!-- ===== Pop-up : nouveau créneau ===== -->
    @if (showSlotForm()) {
      <div class="modal-backdrop" (click)="showSlotForm.set(false)">
        <form class="card modal" (click)="$event.stopPropagation()" (ngSubmit)="createSlot()">
          <h2>📅 Nouveau créneau</h2>
          <label>Début <input name="startAt" type="datetime-local" [(ngModel)]="slot.startAt" required /></label>
          <label>Fin <input name="endAt" type="datetime-local" [(ngModel)]="slot.endAt" required /></label>
          <div class="modal-actions">
            <button type="button" class="btn" (click)="showSlotForm.set(false)">Annuler</button>
            <button type="submit" class="btn primary">Ajouter</button>
          </div>
        </form>
      </div>
    }
  `,
  // ⬇️ NOUVEAU : cartes cliquables, barre de filtre, en-tête des avis
  styles: [`
    .stat.clickable { cursor: pointer; transition: transform .15s, border-color .15s, box-shadow .15s; }
    .stat.clickable:hover { transform: translateY(-2px); border-color: rgba(99,102,241,.6); }
    .stat.clickable.active { border-color: #6366f1; box-shadow: 0 0 0 1px #6366f1 inset; }
    .filter-bar { display: flex; justify-content: space-between; align-items: center; gap: 12px;
                  background: rgba(99,102,241,.1); border: 1px solid rgba(99,102,241,.35);
                  border-radius: 10px; padding: 10px 14px; margin-bottom: 14px; }
    .review-head { display: flex; align-items: center; gap: 10px; }
    .review-head .player { font-weight: 600; }
  `],
})
export class CoachPage {
  private readonly api = inject(CoachingService);
  private readonly coachId = auth.userId();
  protected readonly platform = inject(PlatformService);

  protected readonly bookings = signal<Booking[]>([]);
  protected readonly myOffers = signal<Offer[]>([]);
  protected readonly slots = signal<Slot[]>([]);          // ⬇️ MODIFIÉ : tous les créneaux à venir
  protected readonly rating = signal<any>(null);
  protected readonly message = signal('');
  protected readonly error = signal('');
  protected readonly showOfferForm = signal(false);
  protected readonly showSlotForm = signal(false);
  protected readonly filter = signal<BookingFilter>('all');   // ⬇️ NOUVEAU
  protected readonly busy = signal<number | null>(null);      // ⬇️ NOUVEAU : évite le double clic

  protected readonly levels = LEVELS;
  protected offer = { title: '', description: '', gameId: 1, level: 'INTERMEDIATE', price: 30, durationMinutes: 60 };
  protected slot = { startAt: '', endAt: '' };

  // ---------- Statistiques (recalculées automatiquement) ----------
  protected readonly activeBookings = computed(() => this.bookings().filter((b) => b.status !== 'CANCELLED'));
  protected readonly toConfirm = computed(() => this.bookings().filter((b) => b.status === 'PENDING' && b.paymentStatus === 'PAID').length);
  protected readonly confirmed = computed(() => this.bookings().filter((b) => b.status === 'CONFIRMED').length);
  protected readonly revenue = computed(() =>
    this.activeBookings().filter((b) => b.paymentStatus === 'PAID').reduce((sum, b) => sum + Number(b.price), 0));

  // ⬇️ NOUVEAU — réservations affichées selon la carte cliquée
  protected readonly visibleBookings = computed(() => {
    const list = this.bookings();
    switch (this.filter()) {
      case 'toConfirm': return list.filter((b) => b.status === 'PENDING' && b.paymentStatus === 'PAID');
      case 'confirmed': return list.filter((b) => b.status === 'CONFIRMED');
      case 'paid':      return list.filter((b) => b.paymentStatus === 'PAID' && b.status !== 'CANCELLED');
      default:          return list;
    }
  });

  protected readonly filterLabel = computed(() => ({
    all: 'toutes', toConfirm: 'à confirmer', confirmed: 'confirmées', paid: 'payées',
  })[this.filter()]);

  // ---------- Avis (on accepte plusieurs noms de champs possibles) ----------
  protected readonly feedbacks = computed<any[]>(() => this.rating()?.feedbacks ?? this.rating()?.recentFeedbacks ?? []);
  protected readonly feedbackCount = computed(() => Number(this.rating()?.count ?? this.rating()?.totalFeedbacks ?? this.feedbacks().length));
  protected readonly average = computed(() => Number(this.rating()?.averageRating ?? this.rating()?.average ?? 0));

  // ⬇️ MODIFIÉ — créneaux à venir : libres + réservés (titre de l'offre si réservé)
  protected readonly timeline = computed(() =>
    this.slots().map((s) => {
      const b = this.activeBookings().find((x) => x.slotId === s.id);
      return { id: s.id, start: s.startAt, end: s.endAt, booked: s.booked, label: s.booked ? (b?.offerTitle ?? 'Réservé') : 'Disponible' };
    }));

  constructor() { this.load(); }

  protected displayName(): string {
    if (this.platform.myName()) return this.platform.myName();
    const n = auth.username();
    return n ? n.charAt(0).toUpperCase() + n.slice(1) : 'Coach';
  }

  protected stars(n: number): string {
    const full = Math.max(0, Math.min(5, Math.round(Number(n) || 0)));
    return '★'.repeat(full) + '☆'.repeat(5 - full);
  }

  load() {
    this.api.coachBookings().subscribe({ next: (l) => { this.bookings.set(l); this.platform.load(l.map((b) => b.playerId)); }, error: (e) => this.ko(e) });
    this.api.offers().subscribe({ next: (l) => this.myOffers.set(l.filter((o) => o.coachId === this.coachId)), error: (e) => this.ko(e) });
    this.api.schedule(this.coachId).subscribe({ next: (l) => this.slots.set(l), error: (e) => this.ko(e) });   // ⬇️ MODIFIÉ
    this.api.coachFeedbacks(this.coachId).subscribe({ next: (r) => { this.rating.set(r); this.platform.load(this.feedbacks().map((f) => f.playerId)); }, error: () => this.rating.set(null) });
  }

  // ⬇️ NOUVEAU — actions des cartes
  setFilter(f: BookingFilter) {
    this.filter.set(f);
    this.scrollTo('reservations');
  }

  scrollTo(id: string) {
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  private ok(text: string) { this.busy.set(null); this.error.set(''); this.message.set(text); this.load(); }
  private ko(e: unknown)   { this.busy.set(null); this.message.set(''); this.error.set(errorMessage(e)); }

  createOffer() {
    this.api.createOffer(this.offer).subscribe({
      next: (o) => { this.showOfferForm.set(false); this.ok(`✅ Offre « ${o.title} » créée.`); },
      error: (e) => this.ko(e),
    });
  }
  createSlot() {
    this.api.createSlot(this.slot).subscribe({
      next: () => { this.showSlotForm.set(false); this.slot = { startAt: '', endAt: '' }; this.ok('✅ Créneau ajouté.'); },
      error: (e) => this.ko(e),
    });
  }
  confirm(b: Booking) {
    this.busy.set(b.id);
    this.api.confirm(b.id).subscribe({ next: () => this.ok(`✅ Réservation #${b.id} confirmée.`), error: (e) => this.ko(e) });
  }
  complete(b: Booking) {
    this.busy.set(b.id);
    this.api.complete(b.id).subscribe({ next: () => this.ok(`🏁 Réservation #${b.id} terminée.`), error: (e) => this.ko(e) });
  }
}
