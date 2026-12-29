/** Lancé seul (npm start) : proxy.conf.json envoie /api vers les services, comme avant. */
export const API_URL = '';

export const KEYCLOAK_CONFIG = { url: 'http://localhost:8180', realm: 'esport', clientId: 'esport-frontend' };

export interface Sites { tournaments: string; stream: string; training: string; coaching: string; recruitment: string }

/** Les autres sites de la plateforme : aucun quand la boutique tourne seule. */
export const PLATFORM: Sites | null = null as Sites | null;
