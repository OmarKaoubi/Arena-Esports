import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../api.service';
import { PLATFORM } from '../config';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    <div class="banner">
      @if (background(); as src) { <img [src]="src" alt=""> }
      <h1>Gagne tes matchs, équipe ton profil</h1>
      <p>Bienvenue, {{ auth.displayName() || 'joueur' }}. Chaque victoire rapporte 50 coins. Dépense-les en skins, badges et cadres visibles sur ton profil NexusPlay.</p>
      <div><button routerLink="/store">Voir la boutique</button>
      @if (auth.isLoggedIn()) {
        <button class="secondary" routerLink="/inventory">Mon inventaire</button>
      } @else {
        <button class="secondary" (click)="auth.login()">Connexion</button>
      }</div>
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
  private api = inject(ApiService);
  /** Fond : Fortnite, le jeu dont les cosmétiques sont les plus connus ; sinon le premier du catalogue. */
  background = computed(() => {
    const game = this.api.games().find(g => g.id === 5) ?? this.api.games()[0];
    return PLATFORM && game?.backgroundUrl ? PLATFORM.tournaments + game.backgroundUrl : null;
  });

  constructor() { this.api.loadGames(); }
}
