import Keycloak from 'keycloak-js';

/**
 * Configuration lue au démarrage dans /config.json (dossier public/) :
 *  - securityEnabled=false : aucune connexion, appels libres vers la Gateway
 *  - securityEnabled=true  : connexion Keycloak obligatoire, jeton JWT envoyé à chaque appel
 * Doit être aligné sur esport.security.enabled de la Gateway.
 */
export const config = { securityEnabled: false };

export async function loadConfig(): Promise<void> {
  try {
    const response = await fetch('config.json', { cache: 'no-store' });
    if (response.ok) {
      Object.assign(config, await response.json());
    }
  } catch {
    // pas de config.json : mode libre par défaut
  }
}

/** Client Keycloak partagé : realm "esport", client public "esport-front" (PKCE). */
export const keycloak = new Keycloak({
  url: 'http://localhost:8180',
  realm: 'esport',
  clientId: 'esport-front',
});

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

/** Role principal affiche dans la barre laterale (premier role metier trouve dans le jeton). */
export function mainRole(): string {
  if (!config.securityEnabled) {
    return '';
  }
  const roles = ((keycloak.tokenParsed?.['realm_access'] as { roles?: string[] } | undefined)?.roles) ?? [];
  return ['RECRUITER', 'ORGANIZER', 'COACH', 'PLAYER', 'ADMIN'].find((r) => roles.includes(r)) ?? 'USER';
}
