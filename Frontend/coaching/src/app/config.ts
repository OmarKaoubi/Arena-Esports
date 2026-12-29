/** Adresses utilisées par tout le front (une seule place à modifier). */
export const API_URL = 'http://localhost:8090';          // API Gateway : TOUS les appels passent par elle

export const KEYCLOAK_CONFIG = {
  url: 'http://localhost:8180',                           // serveur Keycloak
  realm: 'esport',
  clientId: 'esport-front',                               // client PUBLIC (pas de secret dans un front)
};

/** Les autres sites de la plateforme complète : null quand le coaching tourne seul (voir config.platform.ts). */
export const PLATFORM: { tournaments: string; stream: string; training: string; store: string; recruitment: string } | null = null;

/** Clé PUBLIABLE Stripe (pk_test_...) : publique par nature, jamais la clé secrète ! */
export const STRIPE_PUBLISHABLE_KEY = 'pk_test_51UqEN3FvBHrOU8PTMnvpKOgEnp4oO4yG8vtmAeI2aZJ7jRM0YWXuM6G3woaLQgjtjTcT1vYfeB9Un4hW9QEgk25J00rUAfgegD';
