import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { KEYCLOAK_CONFIG } from './config';

/** Instance unique de Keycloak. La connexion se fait sur la page Keycloak : le site ne voit jamais le mot de passe. */
export const keycloak = new Keycloak(KEYCLOAK_CONFIG);

@Injectable({ providedIn: 'root' })
export class AuthService {
  /** path : page à ouvrir après la connexion (par défaut, la page actuelle). */
  login(path?: string) { return keycloak.login(path ? { redirectUri: window.location.origin + path } : undefined); }
  logout() { return keycloak.logout({ redirectUri: window.location.origin }); }

  get username(): string { return keycloak.tokenParsed?.['preferred_username'] ?? ''; }
  /** Nom choisi dans Match & Tournoi, sinon celui du compte. */
  readonly displayName = signal(this.username);
  isLoggedIn() { return !!keycloak.authenticated; }
  roles(): string[] { return keycloak.tokenParsed?.realm_access?.roles ?? []; }
  isAdmin() { return this.roles().includes('ADMIN'); }

  /** Identifiant du joueur dans tous les microservices : le "sub" du jeton. */
  playerId(): string { return keycloak.tokenParsed?.sub ?? ''; }
}
