import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { StoreItem } from '../models';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [FormsModule],
  template: `
    <h2>👑 Admin : gestion des objets</h2>
    @if (!auth.isAdmin()) {
      <p class="error">Réservé aux ADMIN (connecte-toi avec admin1).</p>
    } @else {
      <div class="card form">
        <h3>{{ editingId() ? 'Modifier' : 'Ajouter' }} un objet</h3>
        <input [(ngModel)]="form.name" placeholder="Nom">
        <input [(ngModel)]="form.description" placeholder="Description">
        <select [(ngModel)]="form.type">
          <option>SKIN</option><option>BADGE</option>
          <option>EMOTE</option><option>AVATAR_FRAME</option>
        </select>
        <input [(ngModel)]="form.price" type="number" placeholder="Prix">
        <label><input [(ngModel)]="form.available" type="checkbox"> En vente</label>
        <button (click)="save()">{{ editingId() ? 'Enregistrer' : 'Ajouter' }}</button>
        @if (editingId()) { <button class="secondary" (click)="reset()">Annuler</button> }
        @if (message()) { <p class="msg">{{ message() }}</p> }
      </div>

      <div class="card form">
        <h3>💰 Ajouter des coins</h3>
        <select [(ngModel)]="creditPlayer">
          <option [ngValue]="1">player1 (id 1)</option>
          <option [ngValue]="2">admin1 (id 2)</option>
        </select>
        <input [(ngModel)]="creditAmount" type="number" placeholder="Montant">
        <button (click)="addCoins()">Créditer</button>
        @if (creditMsg()) { <p class="msg">{{ creditMsg() }}</p> }
      </div>

      <table>
        <tr><th>ID</th><th>Nom</th><th>Type</th><th>Prix</th><th>En vente</th><th></th></tr>
        @for (i of items(); track i.id) {
          <tr>
            <td>{{ i.id }}</td><td>{{ i.name }}</td><td>{{ i.type }}</td>
            <td>{{ i.price }}</td><td>{{ i.available ? '✅' : '❌' }}</td>
            <td>
              <button (click)="edit(i)">✏️</button>
              <button class="danger" (click)="remove(i)">🗑️</button>
            </td>
          </tr>
        }
      </table>
    }
  `
})
export class AdminPage implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);
  items = signal<StoreItem[]>([]);
  editingId = signal<number | null>(null);
  message = signal('');
  form: StoreItem = this.empty();

  creditPlayer = 1;
  creditAmount = 1000;
  creditMsg = signal('');

  ngOnInit() { this.load(); }

  empty(): StoreItem {
    return { name: '', description: '', type: 'SKIN', price: 0, available: true };
  }
  load() { this.api.getItems().subscribe(d => this.items.set(d)); }
  reset() { this.form = this.empty(); this.editingId.set(null); }
  edit(i: StoreItem) { this.form = { ...i }; this.editingId.set(i.id!); }

  save() {
    const data = { ...this.form };
    const id = this.editingId();
    this.reset();
    const call = id ? this.api.updateItem(id, data) : this.api.createItem(data);
    call.subscribe({
      next: () => { this.message.set('✅ Enregistré'); this.load(); },
      error: e => this.message.set('❌ Erreur ' + e.status)
    });
  }

  remove(i: StoreItem) {
    if (!confirm(`Supprimer ${i.name} ?`)) return;
    this.api.deleteItem(i.id!).subscribe(() => this.load());
  }

  addCoins() {
    this.api.credit(this.creditPlayer, this.creditAmount).subscribe({
      next: (w: any) => this.creditMsg.set(
        `✅ Nouveau solde du joueur ${this.creditPlayer} : ${w.BALANCE ?? w.balance} coins`),
      error: e => this.creditMsg.set('❌ Erreur ' + e.status)
    });
  }
}
