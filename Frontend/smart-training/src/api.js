import Keycloak from 'keycloak-js';

export const keycloak = new Keycloak({ url: 'http://localhost:8180', realm: 'esport', clientId: 'smart-training-web' });

/** Les autres sites de la plateforme (même compte Keycloak). */
export const sites = { tournaments: 'http://localhost:4200', stream: 'http://localhost:4300', coaching: 'http://localhost:4400', store: 'http://localhost:4500', recruitment: 'http://localhost:4600' };

/** Catalogue des jeux de NexusPlay ; vide s'il ne répond pas : les pages affichent alors « Jeu 1 ». */
export const loadGames = () => fetch('http://localhost:8090/api/games').then(r => (r.ok ? r.json() : [])).catch(() => []);

/** Crée le profil NexusPlay du compte connecté s'il n'existe pas encore (compte qui arrive ici en premier). */
export const ensureProfile = () => fetch('http://localhost:8090/api/me', { headers: { Authorization: `Bearer ${keycloak.token}` } }).catch(() => null);

/** Tous les appels passent par l'API Gateway, qui trouve le service dans Eureka. */
const API = 'http://localhost:8090/api/training';

export async function api(path, options = {}) {
  const headers = {};
  if (keycloak.authenticated) {
    await keycloak.updateToken(30).catch(() => keycloak.login());
    headers.Authorization = `Bearer ${keycloak.token}`;
  }
  const res = await fetch(`${API}${path}`, { ...options, headers });
  const body = await res.json().catch(() => null);
  if (!res.ok) throw new Error(body?.detail ?? `Erreur ${res.status}`);
  return body;
}
