import { HttpInterceptorFn } from '@angular/common/http';
import { from, switchMap } from 'rxjs';
import { config, keycloak } from './auth';

/** Mode sécurisé uniquement : ajoute le jeton Keycloak (Bearer) à chaque appel vers la Gateway. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!config.securityEnabled || !keycloak.authenticated || !req.url.startsWith(config.apiUrl + '/')) {
    return next(req);
  }
  return from(keycloak.updateToken(30).catch(() => keycloak.login())).pipe(
    switchMap(() =>
      next(req.clone({ setHeaders: { Authorization: `Bearer ${keycloak.token}` } })),
    ),
  );
};
