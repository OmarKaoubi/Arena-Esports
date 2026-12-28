import Keycloak from 'keycloak-js';
import { KEYCLOAK_CONFIG } from '../config';

/** Instance unique de Keycloak, partagée par toute l'application. */
export const keycloak = new Keycloak(KEYCLOAK_CONFIG);

/** Raccourcis pratiques pour les écrans. */
export const auth = {
  isLoggedIn: () => !!keycloak.authenticated,
  userId: () => (keycloak.tokenParsed?.sub as string) ?? '',            // ⬇️ NOUVEAU : id Keycloak (= coachId / playerId)
  username: () => (keycloak.tokenParsed?.['preferred_username'] as string) ?? '',
  roles: () => (keycloak.tokenParsed?.['realm_access']?.['roles'] as string[]) ?? [],
  hasRole: (role: string) => auth.roles().includes(role),
  login: () => keycloak.login(),
  logout: () => keycloak.logout({ redirectUri: window.location.origin }),
};
