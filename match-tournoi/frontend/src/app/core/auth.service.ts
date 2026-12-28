import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { config } from './config';

export interface CurrentUser {
  username: string;
  name: string;
  email: string;
  roles: string[];
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly kc = new Keycloak(config.keycloak);

  readonly user = signal<CurrentUser | null>(null);
  readonly canWrite = computed(() => {
    const roles = this.user()?.roles ?? [];
    return roles.includes('ADMIN') || roles.includes('ORGANIZER');
  });
  readonly mainRole = computed(() => {
    const roles = this.user()?.roles ?? [];
    return ['ADMIN', 'ORGANIZER', 'PLAYER'].find(r => roles.includes(r)) ?? 'VISITOR';
  });

  /** Redirige vers la page de connexion Keycloak si l'utilisateur n'est pas connecté (PKCE). */
  async init(): Promise<void> {
    await this.kc.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
    const t = this.kc.tokenParsed as Record<string, any> | undefined;
    this.user.set({
      username: t?.['preferred_username'] ?? 'user',
      name: t?.['name'] ?? t?.['preferred_username'] ?? 'Utilisateur',
      email: t?.['email'] ?? '',
      roles: t?.['realm_access']?.roles ?? [],
    });
  }

  async token(): Promise<string | undefined> {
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
