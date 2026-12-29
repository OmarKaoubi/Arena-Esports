import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { Router, provideRouter } from '@angular/router';
import { App } from './app';
import { routes } from './app.routes';
import { keycloak } from './auth.service';
import { AdminPage } from './pages/admin.page';
import { HomePage } from './pages/home.page';
import { StorePage } from './pages/store.page';

const ITEMS = [
  { id: 1, name: 'Dragon Skin', description: '', type: 'SKIN', price: 500, available: true },
  { id: 2, name: 'Champion Badge', description: '', type: 'BADGE', price: 150, available: true },
];

describe('Gaming Store', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => { vi.restoreAllMocks(); keycloak.authenticated = false; keycloak.tokenParsed = undefined; });

  function login(...roles: string[]) {
    keycloak.authenticated = true;
    keycloak.tokenParsed = { sub: 'id-anis', preferred_username: 'anis', realm_access: { roles } };
  }

  it('visiteur : boutique seulement, bouton Connexion', async () => {
    const f = TestBed.createComponent(App);
    await f.whenStable();
    const text = (f.nativeElement as HTMLElement).textContent!;
    expect(text).toContain('Connexion');
    expect(text).not.toContain('Mon inventaire');
    expect(text).not.toContain('Admin');
  });

  it('joueur : son propre portefeuille, sans menu Admin', async () => {
    login('PLAYER');
    const f = TestBed.createComponent(App);
    http.expectOne('/api/wallets/player/id-anis').flush({ id: 1, playerId: 'id-anis', balance: 500 });
    await f.whenStable();
    const text = (f.nativeElement as HTMLElement).textContent!;
    expect(text).toContain('500');
    expect(text).not.toContain('Admin');
  });

  it("achat : pour l'utilisateur connecté, objet déjà possédé non achetable", async () => {
    login('PLAYER');
    const f = TestBed.createComponent(StorePage);
    http.expectOne('/api/store/items').flush(ITEMS);
    http.expectOne('/api/inventory/player/id-anis').flush([{ id: 7, storeItem: ITEMS[1] }]);
    await f.whenStable();
    const buttons = [...(f.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.item button')];
    expect(buttons.map(b => b.disabled)).toEqual([false, true]);
    buttons[0].click();
    const req = http.expectOne('/api/inventory/purchase');
    expect(req.request.body).toEqual({ playerId: 'id-anis', storeItemId: 1 });
    req.flush({ message: 'Solde insuffisant' }, { status: 400, statusText: 'Bad Request' });
    await f.whenStable();
    expect((f.nativeElement as HTMLElement).textContent).toContain('Solde insuffisant');
  });

  it("accueil : bouton Connexion pour un visiteur, nom et carte Admin pour un administrateur", async () => {
    const visitor = TestBed.createComponent(HomePage);
    await visitor.whenStable();
    expect((visitor.nativeElement as HTMLElement).textContent).toContain('Connexion');
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ providers: [provideRouter(routes)] });
    login('PLAYER', 'ADMIN');
    const admin = TestBed.createComponent(HomePage);
    await admin.whenStable();
    const text = (admin.nativeElement as HTMLElement).textContent!;
    expect(text).toContain('Bienvenue, anis');
    expect(text).toContain('Admin');
    expect(text).not.toContain('Connexion');
  });

  it('page privée sans compte : connexion Keycloak, puis la page demandée', async () => {
    const spy = vi.spyOn(keycloak, 'login').mockResolvedValue(undefined);
    await TestBed.inject(Router).navigateByUrl('/history');
    expect(spy).toHaveBeenCalledWith({ redirectUri: window.location.origin + '/history' });
  });

  it("page Admin : un joueur est renvoyé à l'accueil", async () => {
    login('PLAYER');
    const router = TestBed.inject(Router);
    await router.navigateByUrl('/admin');
    expect(router.url).toBe('/');
  });

  it("boutique : la photo de l'objet, sinon un cadre vide", async () => {
    const f = TestBed.createComponent(StorePage);
    http.expectOne('/api/store/items').flush([{ ...ITEMS[0], imageUrl: '/api/store/items/1/image?v=7' }, ITEMS[1]]);
    await f.whenStable();
    const cards = [...(f.nativeElement as HTMLElement).querySelectorAll('.item')];
    expect(cards[0].querySelector('img')!.getAttribute('src')).toBe('/api/store/items/1/image?v=7');
    expect(cards[0].querySelector('img')!.alt).toBe('Dragon Skin');
    expect(cards[1].querySelector('img')).toBeNull();
    expect(cards[1].textContent).toContain('Pas encore de photo');
  });

  it("admin : l'objet est créé, puis sa photo ; un échec de la photo ne crée pas l'objet deux fois", async () => {
    login('ADMIN');
    vi.stubGlobal('URL', Object.assign(URL, { createObjectURL: () => 'blob:x', revokeObjectURL: () => undefined }));
    vi.stubGlobal('createImageBitmap', async () => ({ width: 4000, height: 3000, close: () => undefined }));
    vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockReturnValue({ drawImage: () => undefined } as never);
    let size = '';
    vi.spyOn(HTMLCanvasElement.prototype, 'toBlob').mockImplementation(function (this: HTMLCanvasElement, done, type) {
      size = `${this.width}x${this.height}`;
      done(new Blob(['x'], { type }));
    });
    const f = TestBed.createComponent(AdminPage);
    http.expectOne('/api/store/items').flush([]);
    http.expectOne('/api/wallets/admin/wallets').flush([]);
    http.expectOne('/api/wallets/admin/transactions').flush([]);
    const page = f.componentInstance;
    page.form.name = 'Casque';
    page.choose({ target: { files: [new File(['x'], 'casque.jpg', { type: 'image/jpeg' })], value: 'x' } } as never);
    await vi.waitFor(() => expect(page.preview()).toBe('blob:x'));
    expect(size).toBe('1000x750');

    page.save();
    http.expectOne(r => r.method === 'POST' && r.url === '/api/store/items').flush({ ...page.form, id: 9 });
    http.expectOne('/api/store/items/9/image').flush({ message: 'Photo trop lourde' }, { status: 413, statusText: '' });
    http.expectOne('/api/store/items').flush([]);
    expect(page.message()).toContain('Photo trop lourde');

    page.save();
    http.expectOne(r => r.method === 'PUT' && r.url === '/api/store/items/9').flush({ ...page.form, id: 9 });
    const photo = http.expectOne('/api/store/items/9/image');
    expect(photo.request.headers.get('Content-Type')).toBe('image/webp');
    photo.flush({ ...page.form, id: 9 });
    expect(page.message()).toContain('Casque enregistré');
    vi.unstubAllGlobals();
  });

  it('admin : un fichier qui n’est pas une photo est refusé', async () => {
    login('ADMIN');
    const f = TestBed.createComponent(AdminPage);
    f.componentInstance.choose({ target: { files: [new File(['x'], 'cv.pdf', { type: 'application/pdf' })], value: '' } } as never);
    await vi.waitFor(() => expect(f.componentInstance.message()).toContain('PNG, JPEG ou WebP'));
    expect(f.componentInstance.preview()).toBe('');
  });
});
