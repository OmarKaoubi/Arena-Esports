import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { auth } from './keycloak';

/** Protège une page : il faut être connecté ET avoir le bon rôle. */
export const roleGuard = (role: string): CanActivateFn => () => {
  if (!auth.isLoggedIn()) { auth.login(); return false; }
  return auth.hasRole(role) ? true : inject(Router).parseUrl('/');
};
