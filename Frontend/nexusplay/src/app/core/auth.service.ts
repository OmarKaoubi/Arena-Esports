import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { config } from './config';

export interface CurrentUser {
  id: string;
  username: string;
  name: string;
  email: string;
  roles: string[];
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly kc = new Keycloak(config.keycloak);

  readonly user = signal<CurrentUser | null>(null);
  /** Identifiant du joueur connecté = identifiant de son compte Keycloak. */
  readonly playerId = computed(() => this.user()?.id ?? '');
  /** VISITOR = non connecté : il consulte tournois, matchs, classement et joueurs, sans pouvoir agir. */
  readonly isLoggedIn = computed(() => this.user() !== null);
  readonly isAdmin = computed(() => (this.user()?.roles ?? []).includes('ADMIN'));
  readonly canWrite = computed(() => {
    const roles = this.user()?.roles ?? [];
    return roles.includes('ADMIN') || roles.includes('ORGANIZER');
  });
  readonly mainRole = computed(() => {
    const roles = this.user()?.roles ?? [];
    return ['ADMIN', 'ORGANIZER', 'PLAYER'].find(r => roles.includes(r)) ?? 'VISITOR';
  });

  /**
   * Vérifie silencieusement si une session Keycloak existe (check-sso) : sans session, on reste VISITOR
   * (navigation libre en lecture seule) au lieu d'être redirigé vers la page de connexion.
   */
  async init(): Promise<void> {
    await this.kc.init({
      onLoad: 'check-sso',
      silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    if (!this.kc.authenticated) return;
    const t = this.kc.tokenParsed as Record<string, any> | undefined;
    this.user.set({
      id: t?.['sub'] ?? '',
      username: t?.['preferred_username'] ?? 'user',
      name: t?.['name'] ?? t?.['preferred_username'] ?? 'Utilisateur',
      email: t?.['email'] ?? '',
      roles: t?.['realm_access']?.roles ?? [],
    });
  }

  /** Met à jour le nom affiché (barre latérale) après une modification de profil. */
  setDisplayName(name: string): void {
    this.user.update(u => (u ? { ...u, name } : u));
  }

  login(): void {
    this.kc.login();
  }

  /**
   * Changement de mot de passe : géré par Keycloak (le mot de passe ne transite jamais par notre application).
   * maxAge: 0 force à ressaisir le mot de passe actuel avant de choisir le nouveau ; retour sur la page d'origine.
   */
  changePassword(): void {
    this.kc.login({ action: 'UPDATE_PASSWORD', maxAge: 0, redirectUri: window.location.href });
  }

  /** Page d'inscription Keycloak (nouveau compte, rôle PLAYER par défaut). */
  register(): void {
    this.kc.register();
  }

  /** Jeton du joueur connecté ; {@code undefined} pour un visiteur (la requête part sans Authorization). */
  async token(): Promise<string | undefined> {
    if (!this.kc.authenticated) return undefined;
    try {
      await this.kc.updateToken(30);
    } catch {
      await this.kc.login();
    }
    return this.kc.token;
  }

  logout(): void {
    this.kc.logout({ redirectUri: window.location.origin });
  }
}
