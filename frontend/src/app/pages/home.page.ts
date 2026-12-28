import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="card">
      <span class="badge">SAISON 2026</span>
      <h1>Bienvenue, <span class="brand">{{ username }}</span></h1>
      <p class="hint">Gère ton inventaire, tes coins et tes achats.</p>
      <button routerLink="/store">Voir la boutique</button>
      <button routerLink="/inventory">Mon inventaire</button>
    </div>

    <div class="grid" style="margin-top: 18px">
      <div class="card">
        <h2>Boutique</h2>
        <p class="hint">Achète des skins et des badges.</p>
      </div>
      <div class="card">
        <h2>Historique</h2>
        <p class="hint">Vois tes transactions.</p>
      </div>
      @if (auth.isAdmin()) {
        <div class="card">
          <h2>Admin</h2>
          <p class="hint">Gère les objets et les coins.</p>
        </div>
      }
    </div>
  `,
})
export class HomePage {
  auth = inject(AuthService);
  username = localStorage.getItem('username') ?? 'joueur';
}
