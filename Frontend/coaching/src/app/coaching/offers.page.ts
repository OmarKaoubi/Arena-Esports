import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CoachingService, errorMessage } from './coaching.service';
import { Offer, Slot } from './coaching.models';
import { auth } from '../auth/keycloak';
import { PlatformService } from './platform.service';

@Component({
  selector: 'app-offers',
  imports: [DatePipe, RouterLink],
  template: `
    <section class="hero">
      <div>
        <span class="eyebrow">● SAISON 2026</span>
        <h1>Bienvenue, <span class="accent">{{ displayName() }}</span></h1>
        @if (platform.sites) {
          <p>Trouve un coach pour ton jeu, réserve un créneau et règle ta séance en ligne.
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
      <div class="hero-logo"><span>E</span></div>
    </section>

    <div class="stats">
      <div class="stat"><div class="stat-ico violet">🎯</div>
        <div><div class="stat-value">{{ offers().length }}</div><div class="stat-label">Offres actives</div></div></div>
      <div class="stat"><div class="stat-ico cyan">🧑‍🏫</div>
        <div><div class="stat-value">{{ coachCount() }}</div><div class="stat-label">Coachs</div></div></div>
      <div class="stat"><div class="stat-ico green">🎮</div>
        <div><div class="stat-value">{{ gameCount() }}</div><div class="stat-label">Jeux couverts</div></div></div>
      <div class="stat"><div class="stat-ico red">💶</div>
        <div><div class="stat-value">{{ minPrice() }}</div><div class="stat-label">Prix à partir de</div></div></div>
    </div>

    @if (message()) { <div class="alert success">{{ message() }} <a routerLink="/mes-reservations">Voir mes réservations →</a></div> }
    @if (error()) { <div class="alert error">❌ {{ error() }}</div> }

    <div class="section-title" id="offres"><h2>🎯 Offres de coaching</h2></div>
    @if (coachId || gameId) {
      <p class="muted">{{ coachId ? 'Offres de ' + (platform.name(coachId) || 'ce coach') : 'Offres pour le jeu ' + gameId }} · <a class="accent" href="/">Voir toutes les offres</a></p>
    }
    <div class="grid">
      @for (o of shown(); track o.id) {
        <div class="card">
          <h3>{{ o.title }}</h3>
          @if (platform.sites) {
            <p class="muted">🎮 Jeu {{ o.gameId }}
              @if (platform.name(o.coachId); as coach) { · 🧑‍🏫 <a class="accent" [href]="platform.profile(o.coachId)">{{ coach }}</a> }</p>
          }
          <p class="muted">{{ o.description }}</p>
          <p><span class="tag">{{ o.level }}</span> &nbsp;⏱️ {{ o.durationMinutes }} min · <strong>{{ o.price }} €</strong></p>
          <button class="btn primary" (click)="choose(o)">Voir les créneaux</button>
        </div>
      } @empty {
        <p class="muted">Aucune offre pour le moment (un coach doit en créer une dans « Espace coach »).</p>
      }
    </div>

    @if (selected(); as o) {
      <div class="card">
        <h2>📅 Créneaux libres — {{ o.title }}</h2>
        @for (s of slots(); track s.id) {
          <div class="row">
            <span>{{ s.startAt | date: 'EEEE dd/MM/yyyy HH:mm' }} → {{ s.endAt | date: 'HH:mm' }}</span>
            @if (auth.hasRole('PLAYER')) {
              <button class="btn primary" [disabled]="loading()" (click)="book(o, s)">
                {{ loading() ? 'Réservation…' : 'Réserver' }}
              </button>
            } @else if (!auth.isLoggedIn()) {
              <button class="btn" (click)="auth.login()">Se connecter pour réserver</button>
            }
          </div>
        } @empty {
          <p class="muted">Aucun créneau libre pour ce coach.</p>
        }
      </div>
    }
  `,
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

  // Lien venant d'un autre site : /?coach=<id> (profil NexusPlay) ou /?jeu=<n> (Smart Training)
  private readonly query = new URLSearchParams(location.search);
  protected readonly coachId = this.query.get('coach');
  protected readonly gameId = Number(this.query.get('jeu')) || null;
  protected readonly shown = computed(() => this.offers().filter((o) =>
    (!this.coachId || o.coachId === this.coachId) && (!this.gameId || o.gameId === this.gameId)));

  // Statistiques calculées automatiquement à partir des offres
  protected readonly coachCount = computed(() => new Set(this.offers().map((o) => o.coachId)).size);
  protected readonly gameCount = computed(() => new Set(this.offers().map((o) => o.gameId)).size);
  protected readonly minPrice = computed(() => {
    const prices = this.offers().map((o) => o.price);
    return prices.length ? `${Math.min(...prices)} €` : '—';
  });

  protected displayName(): string {
    if (this.platform.myName()) return this.platform.myName();
    const name = auth.username();
    return name ? name.charAt(0).toUpperCase() + name.slice(1) : 'visiteur';
  }

  constructor() {
    this.api.offers().subscribe({
      next: (list) => { this.offers.set(list.filter((o) => o.active)); this.platform.load(list.map((o) => o.coachId)); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  choose(o: Offer) {
    this.selected.set(o);
    this.slots.set([]);
    this.api.freeSlots(o.coachId).subscribe({
      next: (s) => this.slots.set(s),
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  book(o: Offer, s: Slot) {
    this.message.set(''); this.error.set(''); this.loading.set(true);
    // Côté serveur : coaching → recruitment (réduction) → wallet (solde) → Stripe (PaymentIntent) → RabbitMQ
    this.api.book(o.id, s.id).subscribe({
      next: (b) => {
        this.message.set(`✅ Réservation n°${b.id} créée — prix : ${b.price} € (à payer).`);
        this.loading.set(false);
        this.choose(o);
      },
      error: (e) => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }
}
