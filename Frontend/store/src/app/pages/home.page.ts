import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    <div class="card">
      <span class="badge">SAISON 2026</span>
      <h1>Bienvenue, <span class="brand">{{ auth.displayName() || 'joueur' }}</span></h1>
      <p class="hint">Gère ton inventaire, tes coins et tes achats.</p>
      <button routerLink="/store">Voir la boutique</button>
      @if (auth.isLoggedIn()) {
        <button class="secondary" routerLink="/inventory">Mon inventaire</button>
      } @else {
        <button class="secondary" (click)="auth.login()">Connexion</button>
      }
    </div>

    <div class="grid home">
      <a class="card" routerLink="/store">
        <h2>Boutique</h2>
        <p class="hint">Achète des skins et des badges.</p>
      </a>
      <a class="card" routerLink="/history">
        <h2>Mes coins</h2>
        <p class="hint">Vois ton solde et tes transactions.</p>
      </a>
      @if (auth.isAdmin()) {
        <a class="card" routerLink="/admin">
          <h2>Admin</h2>
          <p class="hint">Gère les objets et les coins.</p>
        </a>
      }
    </div>
  `,
})
export class HomePage {
  auth = inject(AuthService);
}
