import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { keycloak } from './app/auth/keycloak';

// 1) On demande d'abord à Keycloak si l'utilisateur est déjà connecté (sans forcer la connexion)
// 2) Ensuite seulement, on démarre Angular
keycloak
  .init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false })
  .then(() => bootstrapApplication(App, appConfig))
  .catch((err) => console.error('Keycloak : initialisation impossible', err));
