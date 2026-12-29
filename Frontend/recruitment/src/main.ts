import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { config, keycloak, loadConfig } from './app/auth';

// Mode libre : l'application démarre tout de suite.
// Mode sécurisé : connexion Keycloak (PKCE) obligatoire, ou simple vérification quand les visiteurs sont admis.
async function start(): Promise<void> {
  await loadConfig();
  if (config.securityEnabled && config.visitors) {
    // Keycloak dit si l'utilisateur est déjà connecté sur un autre site. S'il ne répond pas : visiteur.
    await keycloak
      .init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false })
      .catch((err) => console.error('Keycloak : initialisation impossible', err));
  } else if (config.securityEnabled) {
    const authenticated = await keycloak.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    if (!authenticated) {
      await keycloak.login();
      return;
    }
  }
  await bootstrapApplication(App, appConfig);
}

start().catch((err) => console.error(err));
