import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { keycloak } from './app/auth.service';

// Keycloak dit d'abord si l'utilisateur est déjà connecté (sans forcer la connexion). S'il ne répond pas,
// la boutique s'ouvre quand même en visiteur.
keycloak
  .init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false })
  .catch((err) => console.error('Keycloak : initialisation impossible', err))
  .then(() => bootstrapApplication(App, appConfig))
  .catch((err) => console.error(err));
