import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { config, keycloak, loadConfig } from './app/auth';

// Mode libre : l'application démarre tout de suite.
// Mode sécurisé : elle ne démarre qu'après la connexion Keycloak (PKCE).
async function start(): Promise<void> {
  await loadConfig();
  if (config.securityEnabled) {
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
