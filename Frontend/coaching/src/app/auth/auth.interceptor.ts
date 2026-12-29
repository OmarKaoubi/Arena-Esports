import { HttpInterceptorFn } from '@angular/common/http';
import { from, switchMap } from 'rxjs';
import { keycloak } from './keycloak';
import { API_URL } from '../config';

/**
 * Ajoute automatiquement "Authorization: Bearer <jeton>" à chaque appel vers la Gateway.
 * Avant l'envoi, on rafraîchit le jeton s'il expire dans moins de 30 s.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(API_URL) || !keycloak.authenticated) {
    return next(req);                                     // visiteur ou autre site : rien à ajouter
  }
  return from(keycloak.updateToken(30)).pipe(
    switchMap(() => next(req.clone({
      setHeaders: { Authorization: `Bearer ${keycloak.token}` },
    }))),
  );
};
