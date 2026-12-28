import { registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, LOCALE_ID, inject, provideAppInitializer, provideBrowserGlobalErrorListeners, provideZoneChangeDetection } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { routes } from './app.routes';
import { firstValueFrom } from 'rxjs';
import { ApiService } from './core/api.service';
import { AvatarService } from './core/avatar.service';
import { AuthService } from './core/auth.service';
import { authInterceptor, errorInterceptor } from './core/interceptors';

registerLocaleData(localeFr);

export const appConfig: ApplicationConfig = {
  providers: [
    { provide: LOCALE_ID, useValue: 'fr' },
    provideBrowserGlobalErrorListeners(),
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(withInterceptors([authInterceptor, errorInterceptor])),
    // Au démarrage : session Keycloak éventuelle (sinon l'utilisateur est un VISITOR en lecture seule).
    // Un joueur connecté voit son profil créé / mis à jour côté serveur (GET /api/me).
    provideAppInitializer(async () => {
      const auth = inject(AuthService);      // inject() doit être appelé avant le premier await
      const api = inject(ApiService);
      const avatars = inject(AvatarService);
      await auth.init();
      avatars.load().subscribe({ error: () => undefined });      // choix d'avatars des joueurs (public, sans bloquer le démarrage)
      if (auth.isLoggedIn()) {
        // Le nom du jeton Keycloak est celui de l'inscription : le nom choisi par le joueur (profil) prime.
        const me = await firstValueFrom(api.me()).catch(() => undefined);
        if (me?.displayName) auth.setDisplayName(me.displayName);
      }
    }),
  ],
};
