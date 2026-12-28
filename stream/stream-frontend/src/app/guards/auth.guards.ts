import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, Role } from '../core/auth.service';

/** Requires a login and one of the roles. */
export function requireRole(...roles: Role[]): CanActivateFn {
  return (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.loggedIn()) {
      if (auth.unavailable()) return router.parseUrl('/streams');
      void auth.login(state.url);
      return false;
    }
    return auth.has(...roles) || router.parseUrl('/forbidden');
  };
}
