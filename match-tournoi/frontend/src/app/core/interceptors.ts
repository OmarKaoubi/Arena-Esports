import { HttpContextToken, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, from, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { config } from './config';
import { ToastService } from './toast.service';

/** Ajoute le JWT Keycloak (rafraîchi automatiquement) à chaque appel vers l'API. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(config.apiUrl)) return next(req);
  const auth = inject(AuthService);
  return from(auth.token()).pipe(
    switchMap(token => next(token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req))
  );
};

/** Requête facultative : son échec n'affiche pas de message (la page fonctionne sans elle). */
export const SILENT = new HttpContextToken<boolean>(() => false);

/** Affiche le message d'erreur renvoyé par l'API (400 / 403 / 404 / 409 ...). */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  if (req.context.get(SILENT)) return next(req);
  const toast = inject(ToastService);
  return next(req).pipe(
    catchError((e: HttpErrorResponse) => {
      const msg =
        e.status === 0 ? 'Serveur injoignable' :
        e.status === 401 ? 'Connecte-toi pour continuer' :
        e.status === 503 ? 'Service momentanément indisponible, réessaie dans quelques secondes' :
        e.error?.message ?? (e.status === 403 ? "Action réservée aux organisateurs" : `Erreur ${e.status}`);
      toast.err(msg);
      return throwError(() => e);
    })
  );
};
