import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { auth } from './auth/keycloak';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly auth = auth;

  /** Le rôle principal affiché sous le nom (PLAYER, COACH ou ADMIN). */
  protected mainRole(): string {
    return ['ADMIN', 'COACH', 'PLAYER'].find((r) => auth.hasRole(r)) ?? 'VISITEUR';
  }

  /** Première lettre du nom, pour l'avatar rond. */
  protected initial(): string {
    return (auth.username() || '?').charAt(0).toUpperCase();
  }
}
