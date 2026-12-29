import { HttpInterceptorFn } from '@angular/common/http';
import { from, switchMap } from 'rxjs';
import { keycloak } from './auth.service';
import { API_URL } from './config';

/** Ajoute le jeton aux appels de l'API, après l'avoir renouvelé s'il expire dans moins de 30 s. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!keycloak.authenticated || !req.url.startsWith(`${API_URL}/api/`)) return next(req);
  // session terminée (déconnexion sur un autre site) : on repasse par la connexion
  return from(keycloak.updateToken(30).catch(() => keycloak.login())).pipe(
    switchMap(() => next(req.clone({ setHeaders: { Authorization: `Bearer ${keycloak.token}` } }))),
  );
};
