import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { AuthService, Role } from '../core/auth.service';
import { requireRole } from './auth.guards';

describe('requireRole', () => {
  const login = vi.fn();
  function run(roles: Role[] | null, unavailable = false) {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            loggedIn: signal(roles !== null),
            unavailable: signal(unavailable),
            has: (...wanted: Role[]) => wanted.some((r) => roles?.includes(r)),
            login,
          },
        },
      ],
    });
    return TestBed.runInInjectionContext(() =>
      requireRole('ADMIN')({} as ActivatedRouteSnapshot, { url: '/admin' } as RouterStateSnapshot),
    );
  }
  const url = (result: unknown) => TestBed.inject(Router).serializeUrl(result as UrlTree);
  beforeEach(() => login.mockClear());

  it('sends an anonymous visitor to the login page and back afterwards', () => {
    expect(run(null)).toBe(false);
    expect(login).toHaveBeenCalledWith('/admin');
  });
  it('redirects a wrong role to /forbidden', () => expect(url(run(['PLAYER']))).toBe('/forbidden'));
  it('lets the right role through', () => expect(run(['ADMIN'])).toBe(true));
  it('does not try to log in when Keycloak is down', () => {
    expect(url(run(null, true))).toBe('/streams');
    expect(login).not.toHaveBeenCalled();
  });
});
