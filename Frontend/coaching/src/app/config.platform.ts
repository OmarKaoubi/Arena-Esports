/** Remplace config.ts dans la plateforme complète (ng build --configuration platform) : même gateway, même realm. */
export const API_URL = 'http://localhost:8090';

export const KEYCLOAK_CONFIG = {
  url: 'http://localhost:8180',
  realm: 'esport',
  clientId: 'coaching-web',
};

/** Les autres sites (même compte Keycloak : on y arrive déjà connecté). */
export const PLATFORM: { tournaments: string; stream: string; training: string; store: string; recruitment: string } | null = {
  tournaments: 'http://localhost:4200',
  stream: 'http://localhost:4300',
  training: 'http://localhost:3000',
  store: 'http://localhost:4500',
  recruitment: 'http://localhost:4600',
};

/** Clé PUBLIABLE Stripe (pk_test_...) : utilisée seulement si le backend a une clé Stripe (sinon paiement simulé). */
export const STRIPE_PUBLISHABLE_KEY = 'pk_test_51UqEN3FvBHrOU8PTMnvpKOgEnp4oO4yG8vtmAeI2aZJ7jRM0YWXuM6G3woaLQgjtjTcT1vYfeB9Un4hW9QEgk25J00rUAfgegD';
