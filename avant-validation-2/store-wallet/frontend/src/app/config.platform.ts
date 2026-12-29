/** Remplace config.ts dans la plateforme complète (ng build --configuration platform) : même gateway, même realm. */
export const API_URL = 'http://localhost:8090';

export const KEYCLOAK_CONFIG = { url: 'http://localhost:8180', realm: 'esport', clientId: 'store-web' };

export interface Sites { tournaments: string; stream: string; training: string; coaching: string; recruitment: string }

/** Les autres sites (même compte Keycloak : on y arrive déjà connecté). */
export const PLATFORM: Sites | null = {
  tournaments: 'http://localhost:4200',
  stream: 'http://localhost:4300',
  training: 'http://localhost:3000',
  coaching: 'http://localhost:4400',
  recruitment: 'http://localhost:4600',
};
