import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { buildActivity, dayLabel, eventData } from './activity';
import { App } from './app';
import { routes } from './app.routes';
import { canRecruit, config, keycloak, loadConfig, manages } from './auth';
import { ActivityComponent } from './pages/activity/activity.component';
import { ApplicationsComponent } from './pages/applications/applications.component';
import { OffersComponent } from './pages/offers/offers.component';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should show the activity menu and the free mode', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Activité');
    expect(text).toContain('Mode libre');
    expect(text).not.toContain('Autres services');   // config.json : le recrutement tourne seul
    expect(canRecruit()).toBe(true);
  });

  describe('dans la plateforme', () => {
    const initial = { ...config };
    const opening = { id: 1, organizationId: 1, gameId: 1, tournamentId: null, title: 'Mid laner', status: 'OPEN', recruiterId: 'r1' };

    /** Compte simulé, comme après le retour de Keycloak. */
    async function session(sub: string | null, ...roles: string[]) {
      await loadConfig();
      Object.assign(config, {
        securityEnabled: true, visitors: true, apiUrl: 'http://gw/api',
        sites: { tournaments: 'http://t', stream: 'http://s', training: 'http://m', coaching: 'http://c', store: 'http://b' },
      });
      keycloak.authenticated = !!sub;
      keycloak.tokenParsed = sub ? { sub, preferred_username: sub, realm_access: { roles } } : undefined;
      keycloak.updateToken = () => Promise.resolve(true);
    }
    async function offers() {
      const fixture = TestBed.createComponent(OffersComponent);
      fixture.detectChanges();
      TestBed.inject(HttpTestingController).expectOne('http://gw/api/openings').flush([opening]);
      await fixture.whenStable();
      fixture.detectChanges();
      return (fixture.nativeElement as HTMLElement).textContent ?? '';
    }
    afterEach(() => Object.assign(config, initial));

    it('un visiteur voit les autres sites et la connexion, pas les candidatures', async () => {
      await session(null);
      const fixture = TestBed.createComponent(App);
      await fixture.whenStable();
      const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
      expect(text).toContain('Autres services');
      expect(text).toContain('Connexion');
      expect(text).not.toContain('Candidatures');
    });

    it('un joueur postule, il ne gère pas les offres', async () => {
      await session('p1', 'PLAYER');
      const text = await offers();
      expect(text).toContain('Postuler');
      expect(text).not.toContain('Ajouter une offre');
      expect(text).not.toContain('🗑');
    });

    it('un recruteur ne gère que ses propres offres', async () => {
      await session('r1', 'RECRUITER');
      const text = await offers();
      expect(text).toContain('Ajouter une offre');
      expect(text).toContain('🗑');
      expect(text).not.toContain('Postuler');
      expect(manages({ recruiterId: 'r2' })).toBe(false);
    });

    it("l'activité est réservée à l'administrateur", async () => {
      await session('p1', 'PLAYER');
      const fixture = TestBed.createComponent(App);
      await fixture.whenStable();
      expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Activité');
      const router = TestBed.inject(Router);
      await router.navigateByUrl('/communications');
      expect(router.url).toBe('/dashboard');
    });

    it('le fil est lisible : des noms et des phrases, aucun identifiant ni JSON', async () => {
      await session('admin', 'ADMIN');
      const http = TestBed.inject(HttpTestingController);
      const fixture = TestBed.createComponent(ActivityComponent);
      fixture.detectChanges();
      http.expectOne('http://gw/api/openings').flush([{ ...opening, createdAt: '2026-12-28T10:00:00' }]);
      http.expectOne('http://gw/api/applications').flush([{ id: 5, openingId: 1, playerId: 'p1', message: 'Bonjour', status: 'PENDING', createdAt: '2026-12-28T11:00:00' }]);
      http.expectOne('http://gw/api/recruitment/events').flush([
        { at: '2026-12-28T12:00:00Z', direction: 'RECU (coaching-service)', routingKey: 'coaching.booked', payload: '{"bookingId":1,"coachId":"c1","playerId":"p1","offerTitle":"Visée"}' },
      ]);
      http.expectOne('http://gw/api/players/p1').flush({ displayName: 'Marouane' });
      http.expectOne('http://gw/api/players/c1').flush({ displayName: 'Coach Amine' });
      http.expectOne('http://gw/api/openings/1/ecosystem').flush({ coaching: { service: 'coaching-service', available: false, data: null } });
      fixture.detectChanges();
      const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
      expect(text).toContain('Marouane a postulé à « Mid laner »');
      expect(text).toContain('Marouane a réservé une séance avec Coach Amine');
      expect(text).toContain('Le coaching est momentanément indisponible');
      expect(text).not.toMatch(/bookingId|coaching\.booked|coaching-service|[{}]/);
      fixture.destroy();
    });

    it('les candidatures affichent les résultats du joueur', async () => {
      await session('p1', 'PLAYER');
      const http = TestBed.inject(HttpTestingController);
      const fixture = TestBed.createComponent(ApplicationsComponent);
      fixture.detectChanges();
      http.expectOne('http://gw/api/ratings/players/p1/all').flush([{ playerId: 'p1', gameId: 1, elo: 1020, matchesPlayed: 3, wins: 2, losses: 1 }]);
      http.expectOne('http://gw/api/openings').flush([opening]);
      http.expectOne('http://gw/api/applications').flush([{ id: 5, openingId: 1, playerId: 'p1', message: '', status: 'PENDING', createdAt: '2026-12-28T11:00:00' }]);
      fixture.detectChanges();
      const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
      expect(text).toContain('2 victoires');
      expect(text).toContain('ELO 1020 · 2 V / 1 D');
      expect(text).toContain('En attente');
    });
  });
});

describe("fil d'activité", () => {
  const event = (routingKey: string, payload: string, direction = 'RECU (match-tournament-service)') => ({ at: '2026-12-29T10:00:00Z', direction, routingKey, payload });

  it('lit le JSON et les records Java, virgules comprises', () => {
    expect(eventData('{"a":1,"b":null}')).toEqual({ a: '1' });
    expect(eventData('Offre[id=3, title=Mid, solide et calme, score=null, at=2026]')).toEqual({ id: '3', title: 'Mid, solide et calme', at: '2026' });
  });

  it('ne répète pas ses propres événements et oublie les comptes supprimés', () => {
    const list = buildActivity([], [], [
      event('offer.accepted', 'OfferAcceptedEvent[playerId=p1, openingTitle=Mid]', 'PUBLIE'),
      event('offer.accepted', '{"playerId":"p1","openingTitle":"Mid"}', 'RECU (via RabbitMQ)'),
      event('coaching.booked', '{"playerId":"p2","coachId":"parti"}'),
      event('player.deleted', 'PlayerDeletedEvent[playerId=parti, occurredAt=x]'),
    ]);
    expect(list.map((a) => a.text)).toEqual(['{0} est recruté : Mid', 'Un joueur a supprimé son compte']);
  });

  it('match : le vainqueur et son score en premier', () => {
    const [m] = buildActivity([], [], [event('match.finished', 'MatchFinishedEvent[firstPlayerId=a, secondPlayerId=b, firstPlayerScore=1, secondPlayerScore=3, winnerId=b, loserId=a]')]);
    expect(m.people).toEqual(['b', 'a']);
    expect(m.detail).toBe('Score : 3 - 1');
  });

  it("regroupe par jour", () => {
    const now = new Date(2026, 11, 29, 9);
    expect(dayLabel(new Date(2026, 11, 29, 1), now)).toBe("Aujourd'hui");
    expect(dayLabel(new Date(2026, 11, 28, 23), now)).toBe('Hier');
    expect(dayLabel(new Date(2026, 11, 20), now)).toContain('20');
  });
});
