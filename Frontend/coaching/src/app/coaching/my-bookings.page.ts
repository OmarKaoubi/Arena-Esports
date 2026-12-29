import { Component, ElementRef, OnDestroy, computed, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { loadStripe, Stripe, StripeCardElement } from '@stripe/stripe-js';
import { CoachingService, errorMessage } from './coaching.service';
import { Booking } from './coaching.models';
import { PlatformService } from './platform.service';
import { STRIPE_PUBLISHABLE_KEY } from '../config';

@Component({
  selector: 'app-my-bookings',
  imports: [DatePipe, FormsModule],
  template: `
    <h1>📋 Mes réservations</h1>

    @if (message()) { <div class="alert success">{{ message() }}</div> }
    @if (error()) { <div class="alert error">❌ {{ error() }}</div> }

    @if (simulated()) {
      <p class="muted">💡 Paiement simulé : Stripe n'est pas configuré sur cette installation, aucun argent n'est débité.</p>
    }

    <table>
      <thead><tr><th>N°</th><th>Offre</th><th>Date</th><th>Prix</th><th>Statut</th><th>Paiement</th><th></th></tr></thead>
      <tbody>
        @for (b of bookings(); track b.id) {
          <tr>
            <td>{{ b.id }}</td>
            <td>{{ b.offerTitle }}
              @if (platform.name(b.coachId); as coach) { <br /><a class="muted" [href]="platform.profile(b.coachId)">avec {{ coach }}</a> }</td>
            <td>{{ b.startAt | date: 'dd/MM/yyyy HH:mm' }}</td>
            <td>{{ b.price }} €</td>
            <td><span class="status {{ b.status }}">{{ b.status }}</span></td>
            <td><span class="status {{ b.paymentStatus }}">{{ b.paymentStatus }}</span></td>
            <td class="actions">
              @if (b.status === 'PENDING' && b.paymentStatus !== 'PAID') {
                <button class="btn primary" (click)="openPay(b)">💳 Payer</button>
              }
              @if (b.status === 'PENDING' || b.status === 'CONFIRMED') {
                <!-- ouvre la fenêtre d'annulation (plus de prompt du navigateur) -->
                <button class="btn danger" (click)="openCancel(b)">Annuler</button>
              }
            </td>
          </tr>
        } @empty {
          <tr><td colspan="7" class="muted">Aucune réservation.</td></tr>
        }
      </tbody>
    </table>

    <!-- Fenêtre de paiement Stripe (toujours dans la page, affichée quand on paie) -->
    <div class="modal-backdrop" [class.open]="!!payingBooking()" (click)="closePay()">
      <div class="modal-box" (click)="$event.stopPropagation()">
        <h2>💳 {{ payingBooking()?.simulatedPayment ? 'Paiement simulé' : 'Paiement sécurisé' }}</h2>
        @if (payingBooking(); as b) {
          <p class="muted">Réservation n°{{ b.id }} · {{ b.offerTitle }} · <strong>{{ b.price }} €</strong></p>
        }

        @if (payingBooking()?.simulatedPayment) {
          <label class="field-label" for="test-card">Carte de test</label>
          <select id="test-card" class="reason-input" [(ngModel)]="testCard">
            <option value="pm_card_visa">💳 Visa (paiement accepté)</option>
            <option value="pm_card_chargeDeclined">🚫 Carte refusée</option>
          </select>
        }
        <div #cardHost class="card-field" [hidden]="payingBooking()?.simulatedPayment"></div>
        @if (cardError()) { <div class="alert error">❌ {{ cardError() }}</div> }

        @if (!payingBooking()?.simulatedPayment) {
          <p class="hint">Test : <code>4242 4242 4242 4242</code> (accepté) · <code>4000 0000 0000 0002</code> (refusé) · date future · CVC au choix</p>
        }

        <div class="modal-actions">
          <button class="btn" (click)="closePay()" [disabled]="paying()">Retour</button>
          <button class="btn primary" (click)="confirmPay()" [disabled]="paying()">
            {{ paying() ? 'Paiement en cours…' : 'Payer ' + (payingBooking()?.price ?? '') + ' €' }}
          </button>
        </div>
        <p class="hint">{{ payingBooking()?.simulatedPayment ? '💡 Simulation : aucun argent n\\'est débité.'
          : '🔒 Les données de carte sont envoyées directement à Stripe, jamais à nos serveurs.' }}</p>
      </div>
    </div>

    <!-- Fenêtre d'annulation -->
    @if (cancellingBooking(); as b) {
      <div class="modal-backdrop open" (click)="closeCancel()">
        <div class="modal-box" (click)="$event.stopPropagation()">
          <h2>🗑️ Annuler la réservation</h2>
          <p class="muted">Réservation n°{{ b.id }} · {{ b.offerTitle }} · {{ b.startAt | date: 'dd/MM/yyyy HH:mm' }}</p>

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
              {{ cancelling() ? 'Annulation…' : 'Confirmer l\\'annulation' }}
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
    .modal-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 14px; }
    .hint { font-size: 12px; color: #8a93a6; margin: 8px 0 0; }
    .field-label { display: block; font-size: 13px; color: #8a93a6; margin: 14px 0 6px; }
    .reason-input { width: 100%; box-sizing: border-box; background: #0d1118; color: #fff; border: 1px solid #2a3142;
      border-radius: 10px; padding: 12px; font: inherit; resize: vertical; }
    .refund-note { background: rgba(56,189,248,.1); border: 1px solid rgba(56,189,248,.35); color: #7dd3fc;
      border-radius: 10px; padding: 10px 12px; margin-top: 12px; }
    .status.REFUNDED { background: rgba(56,189,248,.15); color: #38bdf8; }
  `],
})
export class MyBookingsPage implements OnDestroy {
  private readonly api = inject(CoachingService);
  protected readonly platform = inject(PlatformService);
  protected readonly bookings = signal<Booking[]>([]);
  protected readonly simulated = computed(() => this.bookings().some((b) => b.simulatedPayment));
  protected readonly message = signal('');
  protected readonly error = signal('');

  protected testCard = 'pm_card_visa';

  // État du paiement Stripe
  protected readonly payingBooking = signal<Booking | null>(null);
  protected readonly paying = signal(false);
  protected readonly cardError = signal('');
  private readonly cardHost = viewChild.required<ElementRef<HTMLDivElement>>('cardHost');
  private stripe: Stripe | null = null;
  private card: StripeCardElement | null = null;

  // état de l'annulation
  protected readonly cancellingBooking = signal<Booking | null>(null);
  protected readonly cancelReason = signal('Empêchement');
  protected readonly cancelling = signal(false);
  protected readonly cancelError = signal('');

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
    this.paying.set(true); this.cardError.set('');
    this.api.pay(b.id, this.testCard).subscribe({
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
}
