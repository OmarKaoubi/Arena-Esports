import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CoachingService, errorMessage } from './coaching.service';
import { Booking } from './coaching.models';
import { PlatformService } from './platform.service';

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
    <label class="muted">Carte de test{{ simulated() ? '' : ' Stripe' }} :
      <select [(ngModel)]="card">
        <option value="pm_card_visa">💳 Visa (paiement accepté)</option>
        <option value="pm_card_chargeDeclined">🚫 Carte refusée</option>
      </select>
    </label>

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
                <button class="btn primary" (click)="pay(b)">Payer</button>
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
  `,
})
export class MyBookingsPage {
  private readonly api = inject(CoachingService);
  protected readonly platform = inject(PlatformService);
  protected readonly bookings = signal<Booking[]>([]);
  protected readonly simulated = computed(() => this.bookings().some((b) => b.simulatedPayment));
  protected readonly message = signal('');
  protected readonly error = signal('');
  protected card = 'pm_card_visa';

  constructor() { this.load(); }

  load() {
    this.api.myBookings().subscribe({
      next: (list) => { this.bookings.set(list); this.platform.load(list.map((b) => b.coachId)); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  pay(b: Booking) {
    this.message.set(''); this.error.set('');
    this.api.pay(b.id, this.card).subscribe({
      next: () => { this.message.set(`💳 Réservation n°${b.id} payée (${b.simulatedPayment ? 'simulation' : 'Stripe'}).`); this.load(); },
      error: (e) => this.error.set(errorMessage(e)),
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
