import Keycloak from 'keycloak-js';
import { GAMES, Game } from './models';

export interface Sites { tournaments: string; stream: string; training: string; coaching: string; store: string }

interface Config {
  securityEnabled: boolean;
  /** true : les offres se consultent sans compte ; false : la connexion est demandée dès l'ouverture. */
  visitors: boolean;
  /** Adresse de l'API (openings, applications, recruitment/...) à travers la Gateway. */
  apiUrl: string;
  keycloakUrl: string;
  clientId: string;
  /** Les autres sites de la plateforme complète (même compte) ; null quand le recrutement tourne seul. */
  sites: Sites | null;
  games: Game[];
}

/**
 * Configuration lue au démarrage dans /config.json (dossier public/) :
 *  - securityEnabled=false : aucune connexion, appels libres vers la Gateway
 *  - securityEnabled=true  : compte Keycloak, jeton JWT envoyé à chaque appel
 * Doit être aligné sur esport.security.enabled de la Gateway.
 * Dans la plateforme complète, config.platform.json remplace ce fichier (voir docker-compose.platform.yml).
 */
export const config: Config = {
  securityEnabled: false,
  visitors: false,
  apiUrl: 'http://localhost:8095/recruitment-service/api',
  keycloakUrl: 'http://localhost:8180',
  clientId: 'esport-front',
  sites: null,
  games: GAMES,
};

/** Client Keycloak public (PKCE) du realm "esport", créé une fois la configuration lue. */
export let keycloak: Keycloak;

export async function loadConfig(): Promise<void> {
  try {
    const response = await fetch('config.json', { cache: 'no-store' });
    if (response.ok) {
      Object.assign(config, await response.json());
    }
  } catch {
    // pas de config.json : mode libre par défaut
  }
  if (config.sites) {
    // catalogue de NexusPlay ; s'il ne répond pas, la liste de secours suffit pour consulter les offres
    const games = await fetch(`${config.apiUrl}/games`, { signal: AbortSignal.timeout(4000) }).then((r) => (r.ok ? r.json() : null)).catch(() => null);
    if (Array.isArray(games) && games.length) config.games = games;
  }
  GAMES.splice(0, GAMES.length, ...config.games);
  keycloak = new Keycloak({ url: config.keycloakUrl, realm: 'esport', clientId: config.clientId });
}

/** Toujours vrai en mode libre : il n'y a pas de compte. */
export function loggedIn(): boolean {
  return !config.securityEnabled || !!keycloak.authenticated;
}

/** Après la connexion, on revient sur la page demandée. */
export function login(path = window.location.pathname + window.location.search): void {
  keycloak.login({ redirectUri: window.location.origin + path });
}

export function username(): string {
  if (!config.securityEnabled) {
    return '';
  }
  return (keycloak.tokenParsed?.['preferred_username'] as string) ?? '';
}

export function logout(): void {
  if (config.securityEnabled) {
    keycloak.logout({ redirectUri: window.location.origin });
  }
}

function roles(): string[] {
  return (keycloak?.tokenParsed?.['realm_access'] as { roles?: string[] } | undefined)?.roles ?? [];
}

/** Role principal affiche dans la barre laterale (premier role metier trouve dans le jeton). */
export function mainRole(): string {
  if (!config.securityEnabled || !loggedIn()) {
    return '';
  }
  return ['ADMIN', 'RECRUITER', 'ORGANIZER', 'COACH', 'PLAYER'].find((r) => roles().includes(r)) ?? 'USER';
}

// ---- Droits : les mêmes règles que recruitment-service, qui les vérifie de toute façon. Mode libre : tout est permis.

/** Identifiant du joueur dans tous les microservices : le "sub" du jeton. */
export function myId(): string {
  return keycloak?.tokenParsed?.sub ?? '';
}

export function isAdmin(): boolean {
  return !config.securityEnabled || roles().includes('ADMIN');
}

export function canRecruit(): boolean {
  return !config.securityEnabled || ['RECRUITER', 'ORGANIZER', 'ADMIN'].some((r) => roles().includes(r));
}

export function manages(opening: { recruiterId: string | null } | undefined): boolean {
  return isAdmin() || (!!opening?.recruiterId && opening.recruiterId === myId());
}
