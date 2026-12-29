import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { auth } from './auth/keycloak';
import { PlatformService } from './coaching/platform.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly auth = auth;
  protected readonly platform = inject(PlatformService);

  /** Le rôle principal affiché sous le nom (PLAYER, COACH ou ADMIN). */
  protected mainRole(): string {
    return ['ADMIN', 'COACH', 'PLAYER'].find((r) => auth.hasRole(r)) ?? 'VISITEUR';
  }

  /** Première lettre du nom, pour l'avatar rond. */
  protected initial(): string {
    return (this.platform.myName() || auth.username() || '?').charAt(0).toUpperCase();
  }
}
