import { Component, ElementRef, OnDestroy, computed, inject, signal, viewChild } from '@angular/core';
import { DatePipe } from '@angular/common';
import { loadStripe, Stripe, StripeCardElement } from '@stripe/stripe-js';
import { CoachingService, errorMessage } from './coaching.service';
import { Booking } from './coaching.models';
import { PlatformService } from './platform.service';
import { STRIPE_PUBLISHABLE_KEY } from '../config';
import { checkTestCard, formatExpiry, formatNumber } from './test-card';

@Component({
  selector: 'app-my-bookings',
  imports: [DatePipe],
  template: `
    <h1>📋 Mes réservations</h1>

    @if (message()) { <div class="alert success">{{ message() }}</div> }
    @if (error()) { <div class="alert error">❌ {{ error() }}</div> }

    @if (simulated()) {
      <p class="muted">💡 Paiement simulé : Stripe n'est pas configuré sur cette installation, aucun argent n'est débité.</p>
    }

    <table>
      <thead><tr><th>N°</th><th>Offre</th><th>Coach</th><th>Date</th><th>Prix</th><th>Statut</th><th>Paiement</th><th></th></tr></thead>
      <tbody>
        @for (b of bookings(); track b.id) {
          <tr>
            <td>{{ b.id }}</td>
            <td>{{ b.offerTitle }}</td>
            <td>@if (platform.name(b.coachId); as coach) { <a [href]="platform.profile(b.coachId)">{{ coach }}</a> } @else { {{ b.coachName || '—' }} }</td>
            <td>{{ b.startAt | date: 'dd/MM/yyyy HH:mm' }}</td>
            <td>{{ b.price }} €</td>
            <td><span class="status {{ b.status }}">{{ b.status }}</span></td>
            <td><span class="status {{ b.paymentStatus }}">{{ b.paymentStatus }}</span></td>
            <td class="actions">
              @if (b.status === 'PENDING' && b.paymentStatus !== 'PAID') {
                <button class="btn primary" (click)="openPay(b)">💳 Payer</button>
              }
              @if (b.status === 'PENDING' || b.status === 'CONFIRMED') {
                <button class="btn danger" (click)="openCancel(b)">Annuler</button>
              }
              <!-- ⬇️ NOUVEAU : noter une séance terminée -->
              @if (b.status === 'COMPLETED') {
                @if (rated().includes(b.id)) {
                  <span class="rated">✅ Avis envoyé</span>
                } @else {
                  <button class="btn primary" (click)="openRate(b)">⭐ Noter</button>
                }
              }
            </td>
          </tr>
        } @empty {
          <tr><td colspan="8" class="muted">Aucune réservation.</td></tr>
        }
      </tbody>
    </table>

    <!-- Fenêtre de paiement Stripe (toujours dans la page, affichée quand on paie) -->
    <div class="modal-backdrop" [class.open]="!!payingBooking()" (click)="closePay()">
      <div class="modal-box" (click)="$event.stopPropagation()">
        <h2>💳 {{ payingBooking()?.simulatedPayment ? 'Paiement simulé' : 'Paiement sécurisé' }}</h2>
        @if (payingBooking(); as b) {
          <p class="muted">Réservation n°{{ b.id }} · {{ b.offerTitle }} · avec {{ coachLabel(b) }} · <strong>{{ b.price }} €</strong></p>
        }

        @if (payingBooking()?.simulatedPayment) {
          <!-- Même saisie que Stripe, mais vérifiée ici : le numéro n'est ni envoyé ni gardé, seules les cartes de test passent -->
          <div class="card-field card-form">
            <label>Numéro de carte
              <input #num id="card-number" inputmode="numeric" autocomplete="off" maxlength="19" placeholder="4242 4242 4242 4242"
                     [value]="number()" (input)="number.set(num.value = formatNumber(num.value))"></label>
            <label>Expiration
              <input #exp id="card-expiry" inputmode="numeric" autocomplete="off" maxlength="7" placeholder="MM / AA"
                     [value]="expiry()" (input)="expiry.set(exp.value = formatExpiry(exp.value))"></label>
            <label>CVC
              <input #code id="card-cvc" inputmode="numeric" autocomplete="off" maxlength="3" placeholder="123"
                     [value]="cvc()" (input)="cvc.set(code.value = code.value.replace(digits, ''))" (keyup.enter)="confirmPay()"></label>
          </div>
        }
        <div #cardHost class="card-field" [hidden]="payingBooking()?.simulatedPayment"></div>
        @if (cardError()) { <div class="alert error">❌ {{ cardError() }}</div> }

        <p class="hint">Test : <code>4242 4242 4242 4242</code> (accepté) · <code>4000 0000 0000 0002</code> (refusé) · date future · CVC au choix</p>

        <div class="modal-actions">
          <button class="btn" (click)="closePay()" [disabled]="paying()">Retour</button>
          <button class="btn primary" (click)="confirmPay()" [disabled]="paying()">
            {{ paying() ? 'Paiement en cours…' : 'Payer ' + (payingBooking()?.price ?? '') + ' €' }}
          </button>
        </div>
        <p class="hint">{{ payingBooking()?.simulatedPayment ? '💡 Simulation : aucun argent n\\'est débité. N\\'entre jamais ta vraie carte : seules les cartes de test sont acceptées.'
          : '🔒 Les données de carte sont envoyées directement à Stripe, jamais à nos serveurs.' }}</p>
      </div>
    </div>

    <!-- Fenêtre d'annulation -->
    @if (cancellingBooking(); as b) {
      <div class="modal-backdrop open" (click)="closeCancel()">
        <div class="modal-box" (click)="$event.stopPropagation()">
          <h2>🗑️ Annuler la réservation</h2>
          <p class="muted">Réservation n°{{ b.id }} · {{ b.offerTitle }} · avec {{ coachLabel(b) }} · {{ b.startAt | date: 'dd/MM/yyyy HH:mm' }}</p>

          @if (b.paymentStatus === 'PAID') {
            <div class="refund-note">💸 Cette réservation est payée : <strong>{{ b.price }} €</strong> vous seront remboursés automatiquement.</div>
          }

          <label class="field-label" for="cancel-reason">Raison de l'annulation</label>
          <textarea id="cancel-reason" class="reason-input" rows="3" maxlength="500"
                    [value]="cancelReason()" (input)="cancelReason.set($any($event.target).value)"></textarea>

          @if (cancelError()) { <div class="alert error">❌ {{ cancelError() }}</div> }

          <div class="modal-actions">
            <button class="btn" (click)="closeCancel()" [disabled]="cancelling()">Retour</button>
            <button class="btn danger" (click)="confirmCancel()" [disabled]="cancelling()">
              {{ cancelling() ? 'Annulation…' : "Confirmer l'annulation" }}
            </button>
          </div>
        </div>
      </div>
    }

    <!-- ⬇️ NOUVEAU — Fenêtre de notation -->
    @if (ratingBooking(); as b) {
      <div class="modal-backdrop open" (click)="closeRate()">
        <div class="modal-box" (click)="$event.stopPropagation()">
          <h2>⭐ Noter la séance</h2>
          <p class="muted">{{ b.offerTitle }} · avec {{ coachLabel(b) }} · {{ b.startAt | date: 'dd/MM/yyyy HH:mm' }}</p>

          <div class="stars" role="radiogroup" aria-label="Note de 1 à 5">
            @for (n of [1, 2, 3, 4, 5]; track n) {
              <button type="button" class="star" [class.on]="n <= (hoverStars() || stars())"
                      (mouseenter)="hoverStars.set(n)" (mouseleave)="hoverStars.set(0)"
                      (click)="stars.set(n)" [attr.aria-label]="n + ' étoile(s)'">★</button>
            }
            <span class="stars-label">{{ starsLabel() }}</span>
          </div>

          <label class="field-label" for="rate-comment">Ton commentaire (facultatif)</label>
          <textarea id="rate-comment" class="reason-input" rows="3" maxlength="1000"
                    placeholder="Ce que tu as appris, ce que tu as aimé…"
                    [value]="comment()" (input)="comment.set($any($event.target).value)"></textarea>

          @if (rateError()) { <div class="alert error">❌ {{ rateError() }}</div> }

          <div class="modal-actions">
            <button class="btn" (click)="closeRate()" [disabled]="sendingRate()">Retour</button>
            <button class="btn primary" (click)="confirmRate()" [disabled]="sendingRate() || stars() === 0">
              {{ sendingRate() ? 'Envoi…' : "Envoyer l'avis" }}
            </button>
          </div>
        </div>
      </div>
    }
  `,
  styles: [`
    .modal-backdrop { position: fixed; inset: 0; background: rgba(0,0,0,.6); display: none;
      align-items: center; justify-content: center; z-index: 1000; }
    .modal-backdrop.open { display: flex; }
    .modal-box { background: #151a24; border: 1px solid #2a3142; border-radius: 14px;
      padding: 24px; width: min(460px, 92vw); }
    .modal-box h2 { margin: 0 0 8px; }
    .card-field { background: #0d1118; border: 1px solid #2a3142; border-radius: 10px; padding: 14px; margin: 16px 0 10px; }
    .card-form { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
    .card-form label { font-size: 12px; color: #8a93a6; } .card-form label:first-child { grid-column: 1 / -1; }
    .card-form input { width: 100%; box-sizing: border-box; margin-top: 4px; background: #151a24; color: #fff; border: 1px solid #2a3142;
      border-radius: 8px; padding: 10px; font: inherit; font-size: 16px; letter-spacing: .5px; }
    .modal-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 14px; }
    .hint { font-size: 12px; color: #8a93a6; margin: 8px 0 0; }
    .field-label { display: block; font-size: 13px; color: #8a93a6; margin: 14px 0 6px; }
    .reason-input { width: 100%; box-sizing: border-box; background: #0d1118; color: #fff; border: 1px solid #2a3142;
      border-radius: 10px; padding: 12px; font: inherit; resize: vertical; }
    .refund-note { background: rgba(56,189,248,.1); border: 1px solid rgba(56,189,248,.35); color: #7dd3fc;
      border-radius: 10px; padding: 10px 12px; margin-top: 12px; }
    .status.REFUNDED { background: rgba(56,189,248,.15); color: #38bdf8; }
    /* ⬇️ NOUVEAU : étoiles */
    .stars { display: flex; align-items: center; gap: 4px; margin: 16px 0 4px; }
    .star { background: none; border: none; cursor: pointer; font-size: 34px; line-height: 1;
            color: #3a4254; padding: 0 2px; transition: transform .1s, color .1s; }
    .star:hover { transform: scale(1.15); }
    .star.on { color: #fbbf24; }
    .stars-label { margin-left: 10px; color: #fbbf24; font-weight: 600; }
    .rated { color: #4ade80; font-weight: 600; font-size: 13px; }
  `],
})
export class MyBookingsPage implements OnDestroy {
  private readonly api = inject(CoachingService);
  protected readonly platform = inject(PlatformService);
  protected readonly bookings = signal<Booking[]>([]);
  protected readonly simulated = computed(() => this.bookings().some((b) => b.simulatedPayment));
  protected readonly message = signal('');
  protected readonly error = signal('');

  // Formulaire de carte du paiement simulé (vidé à chaque ouverture)
  protected readonly number = signal('');
  protected readonly expiry = signal('');
  protected readonly cvc = signal('');
  protected readonly formatNumber = formatNumber;
  protected readonly formatExpiry = formatExpiry;
  protected readonly digits = /\D/g;

  // État du paiement Stripe
  protected readonly payingBooking = signal<Booking | null>(null);
  protected readonly paying = signal(false);
  protected readonly cardError = signal('');
  private readonly cardHost = viewChild.required<ElementRef<HTMLDivElement>>('cardHost');
  private stripe: Stripe | null = null;
  private card: StripeCardElement | null = null;

  // État de l'annulation
  protected readonly cancellingBooking = signal<Booking | null>(null);
  protected readonly cancelReason = signal('Empêchement');
  protected readonly cancelling = signal(false);
  protected readonly cancelError = signal('');

  // ⬇️ NOUVEAU — état de la notation
  protected readonly ratingBooking = signal<Booking | null>(null);
  protected readonly stars = signal(0);
  protected readonly hoverStars = signal(0);
  protected readonly comment = signal('');
  protected readonly sendingRate = signal(false);
  protected readonly rateError = signal('');
  protected readonly rated = signal<number[]>([]);      // réservations déjà notées (dans cette session)

  /** Nom du profil NexusPlay ; à défaut, le nom du compte enregistré avec l'offre. */
  protected coachLabel(b: Booking): string { return this.platform.name(b.coachId) || b.coachName || 'ton coach'; }

  constructor() { this.load(); }

  /** Stripe n'est chargé que pour un vrai paiement : jamais en mode simulé. */
  private async mountCard() {
    if (this.card) { this.card.clear(); return; }
    this.stripe = await loadStripe(STRIPE_PUBLISHABLE_KEY).catch(() => null);
    if (!this.stripe) { this.cardError.set('Stripe n\'a pas pu être chargé'); return; }
    this.card = this.stripe.elements({ locale: 'fr' }).create('card', {
      hidePostalCode: true,
      style: {
        base: { color: '#ffffff', fontSize: '16px', '::placeholder': { color: '#8a93a6' } },
        invalid: { color: '#ff6b6b' },
      },
    });
    this.card.mount(this.cardHost().nativeElement);
    this.card.on('change', (e) => this.cardError.set(e.error?.message ?? ''));
  }

  ngOnDestroy() { this.card?.destroy(); }

  load() {
    this.api.myBookings().subscribe({
      next: (list) => { this.bookings.set(list); this.platform.load(list.map((b) => b.coachId)); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  // ---------- Paiement ----------
  openPay(b: Booking) {
    this.message.set(''); this.error.set(''); this.cardError.set('');
    this.number.set(''); this.expiry.set(''); this.cvc.set('');
    this.payingBooking.set(b);
    if (!b.simulatedPayment) this.mountCard();
  }

  closePay() { if (!this.paying()) this.payingBooking.set(null); }

  confirmPay() {
    const b = this.payingBooking();
    if (!b) return;
    if (b.simulatedPayment) { this.paySimulated(b); return; }
    if (!this.stripe || !this.card) return;
    this.paying.set(true); this.cardError.set('');

    this.api.paymentIntent(b.id).subscribe({
      next: async ({ clientSecret }) => {
        const result = await this.stripe!.confirmCardPayment(clientSecret, { payment_method: { card: this.card! } });
        if (result.error) {
          this.cardError.set(result.error.message ?? 'Paiement refusé');
          this.paying.set(false);
          return;
        }
        this.api.syncPayment(b.id).subscribe({
          next: () => {
            this.paying.set(false);
            this.payingBooking.set(null);
            this.message.set(`💳 Réservation n°${b.id} payée (Stripe).`);
            this.load();
          },
          error: (e) => { this.paying.set(false); this.cardError.set(errorMessage(e)); },
        });
      },
      error: (e) => { this.paying.set(false); this.cardError.set(errorMessage(e)); },
    });
  }

  private paySimulated(b: Booking) {
    if (this.paying()) return;
    const card = checkTestCard(this.number(), this.expiry(), this.cvc());
    if ('error' in card) { this.cardError.set(card.error); return; }
    this.paying.set(true); this.cardError.set('');
    this.api.pay(b.id, card.method).subscribe({
      next: () => {
        this.paying.set(false);
        this.payingBooking.set(null);
        this.message.set(`💳 Réservation n°${b.id} payée (simulation).`);
        this.load();
      },
      error: (e) => { this.paying.set(false); this.cardError.set(errorMessage(e)); },
    });
  }

  // ---------- Annulation ----------
  openCancel(b: Booking) {
    this.message.set(''); this.error.set(''); this.cancelError.set('');
    this.cancelReason.set('Empêchement');
    this.cancellingBooking.set(b);
  }

  closeCancel() { if (!this.cancelling()) this.cancellingBooking.set(null); }

  confirmCancel() {
    const b = this.cancellingBooking();
    if (!b) return;
    this.cancelling.set(true); this.cancelError.set('');

    this.api.cancel(b.id, this.cancelReason().trim()).subscribe({
      next: (res) => {
        this.cancelling.set(false);
        this.cancellingBooking.set(null);
        const refunded = (res.paymentStatus as string) === 'REFUNDED';
        this.message.set(refunded
          ? `Réservation n°${b.id} annulée : ${b.price} € remboursés (${b.simulatedPayment ? 'simulation' : 'Stripe'}) 💸`
          : `Réservation n°${b.id} annulée.`);
        this.load();
      },
      error: (e) => { this.cancelling.set(false); this.cancelError.set(errorMessage(e)); },
    });
  }

  // ---------- ⬇️ NOUVEAU — Notation ----------
  protected starsLabel(): string {
    return ['', 'Décevant', 'Moyen', 'Bien', 'Très bien', 'Excellent !'][this.hoverStars() || this.stars()];
  }

  openRate(b: Booking) {
    this.message.set(''); this.error.set(''); this.rateError.set('');
    this.stars.set(0); this.hoverStars.set(0); this.comment.set('');
    this.ratingBooking.set(b);
  }

  closeRate() { if (!this.sendingRate()) this.ratingBooking.set(null); }

  confirmRate() {
    const b = this.ratingBooking();
    if (!b || this.stars() === 0) return;
    this.sendingRate.set(true); this.rateError.set('');

    this.api.feedback(b.id, this.stars(), this.comment().trim()).subscribe({
      next: () => {
        this.sendingRate.set(false);
        this.ratingBooking.set(null);
        this.rated.set([...this.rated(), b.id]);
        this.message.set(`⭐ Merci ! Ton avis (${this.stars()}/5) a été envoyé à ${this.coachLabel(b)}.`);
      },
      error: (e) => {
        this.sendingRate.set(false);
        if (e?.status === 409) {                               // déjà noté (règle métier côté serveur)
          this.rated.set([...this.rated(), b.id]);
          this.ratingBooking.set(null);
          this.message.set('Tu as déjà noté cette séance.');
        } else {
          this.rateError.set(errorMessage(e));
        }
      },
    });
  }
}
