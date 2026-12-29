import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ApiService, errorText } from '../api.service';
import { AuthService } from '../auth.service';
import { TRANSACTIONS, Transaction } from '../models';

@Component({
  selector: 'app-history',
  imports: [DatePipe],
  template: `
    <h2>👛 Mes coins</h2>
    <p class="wallet">Solde : <b>{{ api.balance() ?? '…' }}</b> coins</p>
    <button (click)="load()">🔄 Actualiser</button>
    @if (error()) { <p class="error" role="status">{{ error() }}</p> }

    <h3>🧾 Historique</h3>
    <table>
      <tr><th>Date</th><th>Opération</th><th>Détail</th><th>Coins</th></tr>
      @for (t of transactions(); track t.id) {
        <tr>
          <td>{{ t.occurredAt | date:'dd/MM/yyyy HH:mm' }}</td>
          <td>{{ kinds[t.type]?.label ?? t.type }}</td>
          <td>{{ t.itemName }}</td>
          <td [class.plus]="sign(t) > 0" [class.minus]="sign(t) < 0">{{ sign(t) > 0 ? '+' : sign(t) < 0 ? '−' : '' }}{{ sign(t) ? t.amount : '—' }}</td>
        </tr>
      } @empty { <tr><td colspan="4">Aucune opération pour l'instant.</td></tr> }
    </table>
  `
})
export class HistoryPage {
  api = inject(ApiService);
  private auth = inject(AuthService);
  kinds = TRANSACTIONS;
  transactions = signal<Transaction[]>([]);
  error = signal('');

  constructor() { this.load(); }

  sign(t: Transaction) { return TRANSACTIONS[t.type]?.sign ?? 0; }

  load() {
    const id = this.auth.playerId();
    // le portefeuille d'abord : il s'ouvre à la première visite, avec les coins de bienvenue
    this.api.getWallet(id).subscribe({
      next: () => this.api.getMyTransactions(id).subscribe({
        next: d => { this.transactions.set(d); this.error.set(''); }, error: e => this.error.set('❌ ' + errorText(e))
      }),
      error: e => this.error.set('❌ ' + errorText(e))
    });
  }
}
