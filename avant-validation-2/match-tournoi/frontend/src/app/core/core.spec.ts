import { HttpClient, HttpContext, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ApiService } from './api.service';
import { AuthService, CurrentUser } from './auth.service';
import { config } from './config';
import { SILENT, authInterceptor, errorInterceptor } from './interceptors';
import { NotificationService } from './notification.service';
import { ToastService } from './toast.service';
import { routes } from '../app.routes';

const user = (...roles: string[]): CurrentUser => ({ id: 'p-1', username: 'amine', name: 'Amine', email: '', roles });
const tick = () => new Promise(resolve => setTimeout(resolve));

describe('Rôles', () => {
  it('du visiteur à l’administrateur', () => {
    const auth = TestBed.inject(AuthService);
    expect([auth.isLoggedIn(), auth.canWrite(), auth.mainRole()]).toEqual([false, false, 'VISITOR']);
    auth.user.set(user('PLAYER'));
    expect([auth.canWrite(), auth.isAdmin(), auth.mainRole()]).toEqual([false, false, 'PLAYER']);
    auth.user.set(user('PLAYER', 'ORGANIZER'));
    expect([auth.canWrite(), auth.isAdmin(), auth.mainRole()]).toEqual([true, false, 'ORGANIZER']);
    auth.user.set(user('PLAYER', 'ADMIN'));
    expect([auth.canWrite(), auth.isAdmin(), auth.mainRole()]).toEqual([true, true, 'ADMIN']);
  });

  it('la page des utilisateurs est réservée à l’administrateur', () => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    const guard = routes.find(r => r.path === 'admin/users')!.canActivate![0] as () => unknown;
    const auth = TestBed.inject(AuthService);
    auth.user.set(user('ORGANIZER'));
    expect(TestBed.inject(Router).serializeUrl(TestBed.runInInjectionContext(guard) as never)).toBe('/dashboard');
    auth.user.set(user('ADMIN'));
    expect(TestBed.runInInjectionContext(guard)).toBeTrue();
  });
});

describe('Appels à l’API', () => {
  let http: HttpClient, server: HttpTestingController, toast: ToastService, token: jasmine.Spy;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([authInterceptor, errorInterceptor])), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpClient);
    server = TestBed.inject(HttpTestingController);
    toast = TestBed.inject(ToastService);
    token = spyOn(TestBed.inject(AuthService), 'token').and.resolveTo('jeton');
  });
  afterEach(() => server.verify());

  it('le jeton part vers notre API et jamais vers un autre site', async () => {
    http.get(config.apiUrl + '/me').subscribe();
    http.get('https://ailleurs.test/x').subscribe();
    await tick();
    expect(server.expectOne(config.apiUrl + '/me').request.headers.get('Authorization')).toBe('Bearer jeton');
    expect(server.expectOne('https://ailleurs.test/x').request.headers.has('Authorization')).toBeFalse();
  });

  it('un visiteur appelle l’API sans jeton', async () => {
    token.and.resolveTo(undefined);
    http.get(config.apiUrl + '/tournaments').subscribe();
    await tick();
    expect(server.expectOne(config.apiUrl + '/tournaments').request.headers.has('Authorization')).toBeFalse();
  });

  async function failWith(status: number, body: object | null, context = new HttpContext()) {
    http.get(config.apiUrl + '/x', { context }).subscribe({ error: () => undefined });
    await tick();
    server.expectOne(config.apiUrl + '/x').flush(body, { status, statusText: 'x' });
    return toast.toasts().map(t => t.text);
  }

  it('affiche le message envoyé par l’API', async () => {
    expect(await failWith(403, { message: 'Ton compte a été bloqué par un administrateur' }))
      .toEqual(['Ton compte a été bloqué par un administrateur']);
  });
  it('a un message clair quand l’API n’en donne pas', async () => {
    expect(await failWith(503, null)).toEqual(['Service momentanément indisponible, réessaie dans quelques secondes']);
    expect((await failWith(401, null)).at(-1)).toBe('Connecte-toi pour continuer');
    expect((await failWith(500, null)).at(-1)).toBe('Erreur 500');
  });
  it('se tait pour une requête facultative', async () => {
    expect(await failWith(503, null, new HttpContext().set(SILENT, true))).toEqual([]);
  });
});

describe('Notifications', () => {
  const note = (id: number, read = false) => ({ id, title: 'Alerte ' + id, read }) as never;
  let api: jasmine.SpyObj<ApiService>, service: NotificationService, toast: ToastService;

  beforeEach(() => {
    api = jasmine.createSpyObj('ApiService', ['notifications', 'markNotificationRead', 'markAllNotificationsRead']);
    TestBed.configureTestingModule({ providers: [{ provide: ApiService, useValue: api }] });
    service = TestBed.inject(NotificationService);
    toast = TestBed.inject(ToastService);
    api.notifications.and.returnValue(of({ items: [note(1)], unread: 1 }) as never);
    service.refresh();
  });

  it('seule une nouvelle alerte s’affiche à l’écran, une seule fois', () => {
    expect(toast.toasts()).toEqual([]);                    // première lecture : pas de message
    api.notifications.and.returnValue(of({ items: [note(2), note(1)], unread: 2 }) as never);
    service.refresh();
    service.refresh();
    expect(toast.toasts().map(t => t.text)).toEqual(['Alerte 2']);
    expect(service.unread()).toBe(2);
  });

  it('lire une alerte baisse le compteur sans attendre le serveur', () => {
    api.markNotificationRead.and.returnValue(of(undefined) as never);
    const then = jasmine.createSpy();
    service.read(service.items()[0], then);
    expect([service.unread(), service.items()[0].read]).toEqual([0, true]);
    expect(then).toHaveBeenCalled();
    service.read(service.items()[0]);                      // déjà lue : rien n'est renvoyé
    expect(api.markNotificationRead).toHaveBeenCalledTimes(1);
  });

  it('si l’enregistrement échoue, la liste est relue', () => {
    api.markNotificationRead.and.returnValue(throwError(() => new Error('réseau')));
    service.read(service.items()[0]);
    expect(service.unread()).toBe(1);
  });

  it('une panne ne vide pas la liste', () => {
    api.notifications.and.returnValue(throwError(() => new Error('réseau')));
    service.refresh();
    expect(service.items().length).toBe(1);
  });
});
