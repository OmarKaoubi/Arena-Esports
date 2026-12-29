import { Component, OnDestroy, inject, signal } from '@angular/core';
import { of, switchMap } from 'rxjs';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, errorText } from '../api.service';
import { PLATFORM } from '../config';
import { Player, StoreItem, TRANSACTIONS, TYPES, Transaction, Wallet } from '../models';
import { Picture, shrink } from '../picture';

@Component({
  selector: 'app-admin',
  imports: [FormsModule, DatePipe, Picture],
  template: `
    <h2>Gestion de la boutique</h2>
      <div class="card form">
        <h3>{{ editingId() ? 'Modifier' : 'Ajouter' }} un objet</h3>
        <label class="photo" [class.over]="over()" (dragover)="$event.preventDefault(); over.set(true)" (dragleave)="over.set(false)" (drop)="drop($event)">
          @if (preview() || form.imageUrl) {
            @if (preview(); as url) { <img [src]="url" alt="Aperçu de la photo"> } @else { <app-picture [item]="form" /> }
            <span>Changer la photo</span>
          } @else {
            <span><b>Ajouter une photo</b><br>Clique ou dépose une image ici (PNG, JPEG, WebP)</span>
          }
          <input type="file" accept="image/png,image/jpeg,image/webp" aria-label="Photo de l'objet" (change)="choose($event)">
        </label>
        @if (preview() || form.imageUrl) { <button type="button" class="secondary" (click)="removePhoto()">Retirer la photo</button> }
        <input [(ngModel)]="form.name" placeholder="Nom" aria-label="Nom">
        <input [(ngModel)]="form.description" placeholder="Description" aria-label="Description">
        <select [(ngModel)]="form.type" aria-label="Type">
          @for (t of typeNames; track t) { <option [value]="t">{{ types[t].label }}</option> }
        </select>
        @if (api.games().length) {
          <select [(ngModel)]="form.gameId" aria-label="Jeu"><option [ngValue]="null">Aucun jeu en particulier</option>@for (g of api.games(); track g.id) { <option [ngValue]="g.id">{{ g.name }}</option> }</select>
        }
        <input [(ngModel)]="form.price" type="number" min="1" placeholder="Prix en coins" aria-label="Prix en coins">
        <label class="check"><input [(ngModel)]="form.available" type="checkbox"> En vente</label>
        <button (click)="save()" [disabled]="saving()">{{ saving() ? 'Envoi…' : editingId() ? 'Enregistrer' : 'Ajouter' }}</button>
        @if (editingId()) { <button class="secondary" (click)="reset()">Annuler</button> }
        @if (message()) { <p class="msg">{{ message() }}</p> }
      </div>

      <div class="card form">
        <h3>💰 Ajouter des coins</h3>
        @if (platform) {
          <input [ngModel]="query" (ngModelChange)="search($event)" placeholder="Chercher un joueur par son nom">
          @for (p of found(); track p.id) {
            <button class="secondary" (click)="pick(p)">{{ p.displayName }}</button>
          }
          @if (chosen(); as p) { <p>Joueur choisi : <b>{{ p.displayName }}</b> <span class="hint">&#64;{{ p.username }}</span></p> }
        } @else {
          <input [(ngModel)]="creditPlayer" placeholder="Identifiant du joueur">
        }
        <input [(ngModel)]="creditAmount" type="number" min="1" placeholder="Montant">
        <button (click)="addCoins()" [disabled]="!creditPlayer || !(creditAmount > 0)">Créditer</button>
        @if (creditMsg()) { <p class="msg">{{ creditMsg() }}</p> }
      </div>

      <table>
        <tr><th>Photo</th><th>Nom</th><th>Type</th><th>Prix</th><th>En vente</th><th></th></tr>
        @for (i of items(); track i.id) {
          <tr>
            <td><app-picture class="thumb" [item]="i" /></td><td>{{ i.name }}</td><td>{{ types[i.type].label }}</td>
            <td>{{ i.price }}</td><td>{{ i.available ? '✅' : '❌' }}</td>
            <td>
              <button (click)="edit(i)">Modifier</button>
              <button class="danger" (click)="remove(i)">Supprimer</button>
            </td>
          </tr>
        }
      </table>

      <h3>👛 Portefeuilles ({{ wallets().length }})</h3>
      <table>
        <tr><th>Joueur</th><th>Solde</th></tr>
        @for (w of wallets(); track w.id) { <tr><td>{{ name(w.playerId) }}</td><td>{{ w.balance }}</td></tr> }
        @empty { <tr><td colspan="2">Aucun portefeuille ouvert.</td></tr> }
      </table>

      <h3>🧾 Dernières transactions</h3>
      <table>
        <tr><th>Date</th><th>Joueur</th><th>Opération</th><th>Détail</th><th>Coins</th></tr>
        @for (t of transactions(); track t.id) {
          <tr><td>{{ t.occurredAt | date:'dd/MM/yyyy HH:mm' }}</td><td>{{ name(t.playerId) }}</td><td>{{ kinds[t.type]?.label ?? t.type }}</td><td>{{ t.itemName }}</td><td>{{ t.amount }}</td></tr>
        } @empty { <tr><td colspan="5">Aucune transaction.</td></tr> }
      </table>
  `
})
export class AdminPage implements OnDestroy {
  api = inject(ApiService);
  platform = PLATFORM;
  kinds = TRANSACTIONS;
  types = TYPES;
  typeNames = Object.keys(TYPES);
  items = signal<StoreItem[]>([]);
  editingId = signal<number | null>(null);
  message = signal('');
  form: StoreItem = this.empty();

  /** Photo choisie mais pas encore envoyée : elle part avec « Ajouter » ou « Enregistrer ». */
  private photo: Blob | null = null;
  private photoRemoved = false;
  preview = signal('');
  over = signal(false);
  saving = signal(false);

  creditPlayer = '';
  creditAmount = 1000;
  query = '';
  found = signal<Player[]>([]);
  chosen = signal<Player | null>(null);
  wallets = signal<Wallet[]>([]);
  transactions = signal<Transaction[]>([]);
  names = signal<Record<string, string>>({});
  creditMsg = signal('');

  constructor() { this.api.loadGames(); this.load(); this.loadWallets(); }

  empty(): StoreItem {
    return { name: '', description: '', type: 'SKIN', price: 100, available: true, gameId: null };
  }
  load() {
    this.api.getItems().subscribe({ next: d => this.items.set(d), error: e => this.message.set('❌ ' + errorText(e)) });
  }
  loadWallets() {
    this.api.getAllWallets().subscribe({
      next: d => {
        this.wallets.set(d);
        for (const w of d) {
          if (this.names()[w.playerId]) continue;
          this.api.player(w.playerId).subscribe(p => { if (p) this.names.update(n => ({ ...n, [p.id]: p.displayName })); });
        }
      },
      error: e => this.creditMsg.set('❌ ' + errorText(e))
    });
    this.api.getTransactions().subscribe({ next: d => this.transactions.set(d.reverse().slice(0, 50)), error: () => undefined });
  }
  name(id: string) { return this.names()[id] ?? id; }

  search(q: string) {
    this.query = q;
    this.api.searchPlayers(q).subscribe(d => { if (this.query === q) this.found.set(d); });
  }
  pick(p: Player) { this.chosen.set(p); this.creditPlayer = p.id; this.found.set([]); this.query = ''; }
  reset() { this.form = this.empty(); this.editingId.set(null); this.setPhoto(null); }
  edit(i: StoreItem) {
    this.reset();
    this.form = { ...i };
    this.editingId.set(i.id!);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }
  ngOnDestroy() { this.setPhoto(null); }

  choose(event: Event) {
    const field = event.target as HTMLInputElement;
    this.pickPhoto(field.files?.[0]);
    field.value = '';   // rechoisir le même fichier doit fonctionner
  }
  drop(event: DragEvent) {
    event.preventDefault();
    this.over.set(false);
    this.pickPhoto(event.dataTransfer?.files[0]);
  }
  private async pickPhoto(file?: File) {
    if (!file) return;
    try {
      this.setPhoto(await shrink(file));
      this.message.set('');
    } catch (e) {
      this.message.set('❌ ' + (e as Error).message);
    }
  }
  private setPhoto(photo: Blob | null) {
    if (this.preview()) URL.revokeObjectURL(this.preview());
    this.photo = photo;
    this.photoRemoved = false;
    this.preview.set(photo ? URL.createObjectURL(photo) : '');
  }
  removePhoto() {
    this.setPhoto(null);
    if (this.form.imageUrl) { this.photoRemoved = true; this.form.imageUrl = null; this.form.artworkUrl = null; }
  }

  save() {
    const data = { ...this.form };
    const id = this.editingId();
    const { photo, photoRemoved } = this;
    this.saving.set(true);
    (id ? this.api.updateItem(id, data) : this.api.createItem(data)).pipe(
      switchMap(item => {
        this.editingId.set(item.id!);   // si seule la photo échoue, réessayer ne crée pas l'objet une deuxième fois
        return photo ? this.api.saveImage(item.id!, photo) : photoRemoved ? this.api.deleteImage(item.id!) : of(item);
      }),
    ).subscribe({
      next: item => { this.saving.set(false); this.message.set(`✅ ${item.name} enregistré`); this.reset(); this.load(); },
      error: e => { this.saving.set(false); this.message.set('❌ ' + errorText(e)); this.load(); }
    });
  }

  remove(i: StoreItem) {
    if (!confirm(`Supprimer ${i.name} ?`)) return;
    this.api.deleteItem(i.id!).subscribe({
      next: () => { this.message.set('✅ Supprimé'); this.load(); },
      error: e => this.message.set('❌ ' + errorText(e))
    });
  }

  addCoins() {
    this.api.credit(this.creditPlayer, this.creditAmount).subscribe({
      next: w => {
        this.creditMsg.set(`✅ Nouveau solde de ${this.chosen()?.displayName ?? this.creditPlayer} : ${w.balance} coins`);
        this.loadWallets();
      },
      error: e => this.creditMsg.set('❌ ' + errorText(e))
    });
  }
}
