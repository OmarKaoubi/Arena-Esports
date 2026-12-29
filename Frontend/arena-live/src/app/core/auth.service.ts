import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../environments/environment';

export type Role = 'VISITOR' | 'PLAYER' | 'COACH' | 'ORGANIZATION' | 'ADMIN';

export interface Session { id: string; name: string; roles: Role[]; }

/** Wraps keycloak-js. Tokens stay in memory only. The UI uses roles for display; the backend enforces them. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak(environment.keycloak);
  private readonly session = signal<Session | null>(null);

  readonly user = this.session.asReadonly();
  readonly unavailable = signal(false);
  readonly loggedIn = computed(() => this.session() !== null);
  readonly isAdmin = computed(() => this.has('ADMIN'));
  readonly canStream = computed(() => this.has('PLAYER', 'ADMIN'));
  readonly canChat = computed(() => this.has('PLAYER', 'COACH', 'ORGANIZATION', 'ADMIN'));

  has(...roles: Role[]): boolean {
    return this.session()?.roles.some((r) => roles.includes(r)) ?? false;
  }

  owns(streamerId: string): boolean {
    return this.session()?.id === streamerId;
  }

  async init(): Promise<void> {
    this.keycloak.onTokenExpired = () => void this.token();
    this.keycloak.onAuthLogout = () => this.session.set(null);
    try {
      await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        messageReceiveTimeout: 5000,
        silentCheckSsoRedirectUri: `${location.origin}/silent-check-sso.html`,
      });
      this.readSession();
    } catch (error) {
      // The public pages keep working without Keycloak
      console.warn('Keycloak is not reachable', error);
      this.unavailable.set(true);
    }
  }

  /** A token valid for at least 30 seconds, or null when logged out. */
  async token(): Promise<string | null> {
    if (!this.keycloak.authenticated) return null;
    try {
      await this.keycloak.updateToken(30);
    } catch {
      this.keycloak.clearToken();
      this.session.set(null);
      return null;
    }
    return this.keycloak.token ?? null;
  }

  /** The current token without refreshing, for requests sent while the page is closing. */
  get currentToken(): string | undefined {
    return this.keycloak.token;
  }

  login(returnUrl = location.pathname + location.search): Promise<void> {
    return this.keycloak.login({ redirectUri: location.origin + returnUrl });
  }

  register(): Promise<void> {
    return this.keycloak.register({ redirectUri: location.origin + '/streams' });
  }

  logout(): Promise<void> {
    return this.keycloak.logout({ redirectUri: location.origin + '/' });
  }

  private readSession(): void {
    const claims = this.keycloak.tokenParsed;
    if (!this.keycloak.authenticated || !claims?.sub) return;
    this.session.set({
      id: claims.sub,
      name: (claims['preferred_username'] as string | undefined) ?? claims.sub,
      // The shared esport realm calls the organization role ORGANIZER
      roles: (claims.realm_access?.roles ?? []).map((r) => (r === 'ORGANIZER' ? 'ORGANIZATION' : r)) as Role[],
    });
  }
}
