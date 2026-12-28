import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../api.service';

@Component({
  selector: 'app-history',
  standalone: true,
  template: `
    <h2>📜 Historique du wallet</h2>
    <p class="hint">Transactions enregistrées par le wallet-service après réception des événements RabbitMQ.</p>
    <button (click)="load()">🔄 Actualiser</button>
    @if (error()) { <p class="error">{{ error() }}</p> }

    <h3>👛 Soldes</h3>
    <table>
      <tr>@for (c of walletCols(); track c) { <th>{{ c }}</th> }</tr>
      @for (w of wallets(); track $index) {
        <tr>@for (c of walletCols(); track c) { <td>{{ w[c] }}</td> }</tr>
      }
    </table>

    <h3>🧾 Transactions</h3>
    <table>
      <tr>@for (c of txCols(); track c) { <th>{{ c }}</th> }</tr>
      @for (t of transactions(); track $index) {
        <tr>@for (c of txCols(); track c) { <td>{{ t[c] }}</td> }</tr>
      } @empty {
        <tr><td>Aucune transaction : fais un achat dans la Boutique 🛒</td></tr>
      }
    </table>
  `
})
export class HistoryPage implements OnInit {
  private api = inject(ApiService);
  transactions = signal<any[]>([]);
  txCols = signal<string[]>([]);
  wallets = signal<any[]>([]);
  walletCols = signal<string[]>([]);
  error = signal('');

  ngOnInit() { this.load(); }

  load() {
    this.api.getTransactions().subscribe({
      next: data => {
        const list = [...data].reverse();
        this.transactions.set(list);
        this.txCols.set(list.length ? Object.keys(list[0]) : []);
        this.error.set('');
      },
      error: e => this.error.set('❌ Erreur ' + e.status)
    });
    this.api.getAllWallets().subscribe(data => {
      this.wallets.set(data);
      this.walletCols.set(data.length ? Object.keys(data[0]) : []);
    });
  }
}
