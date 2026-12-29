import { AfterViewInit, Component, ElementRef, OnDestroy, inject, signal, viewChild } from '@angular/core';
import { DatePipe } from '@angular/common';
import { loadStripe, Stripe, StripeCardElement } from '@stripe/stripe-js';   // ⬇️ NOUVEAU
import { CoachingService, errorMessage } from './coaching.service';
import { Booking } from './coaching.models';
import { STRIPE_PUBLISHABLE_KEY } from '../config';                          // ⬇️ NOUVEAU

@Component({
  selector: 'app-my-bookings',
  imports: [DatePipe],
  template: `
    <h1>📋 Mes réservations</h1>

    @if (message()) { <div class="alert success">{{ message() }}</div> }
    @if (error()) { <div class="alert error">❌ {{ error() }}</div> }

    <table>
      <thead><tr><th>N°</th><th>Offre</th><th>Date</th><th>Prix</th><th>Statut</th><th>Paiement</th><th></th></tr></thead>
      <tbody>
        @for (b of bookings(); track b.id) {
          <tr>
            <td>{{ b.id }}</td>
            <td>{{ b.offerTitle }}</td>
            <td>{{ b.startAt | date: 'dd/MM/yyyy HH:mm' }}</td>
            <td>{{ b.price }} €</td>
            <td><span class="status {{ b.status }}">{{ b.status }}</span></td>
            <td><span class="status {{ b.paymentStatus }}">{{ b.paymentStatus }}</span></td>
            <td class="actions">
              @if (b.status === 'PENDING' && b.paymentStatus !== 'PAID') {
                <button class="btn primary" (click)="openPay(b)">💳 Payer</button>
              }
              @if (b.status === 'PENDING' || b.status === 'CONFIRMED') {
                <button class="btn danger" (click)="cancel(b)">Annuler</button>
              }
            </td>
          </tr>
        } @empty {
          <tr><td colspan="7" class="muted">Aucune réservation.</td></tr>
        }
      </tbody>
    </table>

    <!-- ⬇️ NOUVEAU — fenêtre de paiement Stripe (toujours dans la page, affichée quand on paie) -->
    <div class="pay-backdrop" [class.open]="!!payingBooking()" (click)="closePay()">
      <div class="pay-modal" (click)="$event.stopPropagation()">
        <h2>💳 Paiement sécurisé</h2>
        @if (payingBooking(); as b) {
          <p class="muted">Réservation n°{{ b.id }} · {{ b.offerTitle }} · <strong>{{ b.price }} €</strong></p>
        }

        <div #cardHost class="card-field"></div>
        @if (cardError()) { <div class="alert error">❌ {{ cardError() }}</div> }

        <p class="hint">Test : <code>4242 4242 4242 4242</code> (accepté) · <code>4000 0000 0000 0002</code> (refusé) · date future · CVC au choix</p>

        <div class="pay-actions">
          <button class="btn" (click)="closePay()" [disabled]="paying()">Annuler</button>
          <button class="btn primary" (click)="confirmPay()" [disabled]="paying()">
            {{ paying() ? 'Paiement en cours…' : 'Payer ' + (payingBooking()?.price ?? '') + ' €' }}
          </button>
        </div>
        <p class="hint">🔒 Les données de carte sont envoyées directement à Stripe, jamais à nos serveurs.</p>
      </div>
    </div>
  `,
  styles: [`
    .pay-backdrop { position: fixed; inset: 0; background: rgba(0,0,0,.6); display: none;
                    align-items: center; justify-content: center; z-index: 1000; }
    .pay-backdrop.open { display: flex; }
    .pay-modal { background: #151a24; border: 1px solid #2a3142; border-radius: 14px;
                 padding: 24px; width: min(460px, 92vw); }
    .pay-modal h2 { margin: 0 0 8px; }
    .card-field { background: #0d1118; border: 1px solid #2a3142; border-radius: 10px; padding: 14px; margin: 16px 0 10px; }
    .pay-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 14px; }
    .hint { font-size: 12px; color: #8a93a6; margin: 8px 0 0; }
  `],
})
export class MyBookingsPage implements AfterViewInit, OnDestroy {
  private readonly api = inject(CoachingService);
  protected readonly bookings = signal<Booking[]>([]);
  protected readonly message = signal('');
  protected readonly error = signal('');

  // ⬇️ NOUVEAU — état du paiement Stripe
  protected readonly payingBooking = signal<Booking | null>(null);
  protected readonly paying = signal(false);
  protected readonly cardError = signal('');
  private readonly cardHost = viewChild.required<ElementRef<HTMLDivElement>>('cardHost');
  private stripe: Stripe | null = null;
  private card: StripeCardElement | null = null;

  constructor() { this.load(); }

  // ⬇️ NOUVEAU — charge Stripe et place le champ de carte dans la fenêtre
  async ngAfterViewInit() {
    this.stripe = await loadStripe(STRIPE_PUBLISHABLE_KEY);
    if (!this.stripe) { this.error.set('Stripe n\'a pas pu être chargé'); return; }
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
      next: (list) => this.bookings.set(list),
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  // ⬇️ NOUVEAU — ouvre / ferme la fenêtre de paiement
  openPay(b: Booking) {
    this.message.set(''); this.error.set(''); this.cardError.set('');
    this.card?.clear();
    this.payingBooking.set(b);
  }

  closePay() { if (!this.paying()) this.payingBooking.set(null); }

  // ⬇️ NOUVEAU — 1) secret au backend · 2) carte → Stripe · 3) le backend vérifie chez Stripe
  confirmPay() {
    const b = this.payingBooking();
    if (!b || !this.stripe || !this.card) return;
    this.paying.set(true); this.cardError.set('');

    this.api.paymentIntent(b.id).subscribe({
      next: async ({ clientSecret }) => {
        const result = await this.stripe!.confirmCardPayment(clientSecret, { payment_method: { card: this.card! } });
        if (result.error) {                         // carte refusée, numéro invalide… → on peut réessayer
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

  cancel(b: Booking) {
    const reason = prompt('Raison de l\'annulation ?', 'Empêchement');
    if (reason === null) return;
    this.api.cancel(b.id, reason).subscribe({
      next: () => { this.message.set(`Réservation n°${b.id} annulée.`); this.load(); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }
}
