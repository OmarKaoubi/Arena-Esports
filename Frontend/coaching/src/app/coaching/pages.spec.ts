import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { CoachPage } from './coach.page';
import { MyBookingsPage } from './my-bookings.page';
import { OffersPage } from './offers.page';
import { checkTestCard, formatExpiry, formatNumber } from './test-card';

const API = 'http://localhost:8090/api/coaching';
const offer = (id: number, coachId: string, gameId: number, price: number) =>
  ({ id, coachId, coachName: 'nom-' + coachId, gameId, title: 'Offre ' + id, description: '', level: 'BEGINNER', price, durationMinutes: 60, active: true });
const slot = (id: number, booked: boolean) => ({ id, coachId: 'a', startAt: '2027-01-05T18:00:00', endAt: '2027-01-05T19:00:00', booked });
const booking = (id: number, status: string, paymentStatus: string) =>
  ({ id, offerId: 1, offerTitle: 'Séance ' + id, slotId: id, coachId: 'a', coachName: 'nom-a', playerId: 'p', startAt: '2027-01-05T18:00:00',
     endAt: '2027-01-05T19:00:00', price: 30, status, paymentStatus, simulatedPayment: true });

let http: HttpTestingController;
beforeEach(() => {
  Element.prototype.scrollIntoView = () => undefined;
  TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
  http = TestBed.inject(HttpTestingController);
});
const text = (f: ComponentFixture<unknown>) => { f.detectChanges(); return (f.nativeElement as HTMLElement).textContent!.replace(/\s+/g, ' '); };
const click = (f: ComponentFixture<unknown>, selector: string, label: string) => {
  f.detectChanges();
  const el = [...(f.nativeElement as HTMLElement).querySelectorAll<HTMLElement>(selector)].find((e) => e.textContent!.includes(label));
  if (!el) throw new Error('introuvable : ' + label);
  el.click();
};
const titles = (f: ComponentFixture<unknown>) => { f.detectChanges(); return [...(f.nativeElement as HTMLElement).querySelectorAll('.offer h3')].map((e) => e.textContent); };

describe('Offres', () => {
  it('filtre par coach et par jeu, trie par prix, puis tout afficher', () => {
    const f = TestBed.createComponent(OffersPage);
    http.expectOne(API + '/offers').flush([offer(1, 'a', 1, 30), offer(2, 'b', 2, 15), offer(3, 'a', 2, 20)]);
    expect(titles(f)).toEqual(['Offre 1', 'Offre 2', 'Offre 3']);
    click(f, '.stat', 'Coachs'); click(f, '.chip', 'nom-a');
    expect(titles(f)).toEqual(['Offre 1', 'Offre 3']);
    click(f, '.stat', 'Prix à partir de');
    expect(titles(f)).toEqual(['Offre 3', 'Offre 1']);
    click(f, '.stat', 'Jeux couverts'); click(f, '.chip', 'Jeu 1');
    expect(titles(f)).toEqual(['Offre 1']);
    click(f, 'button', 'Tout afficher');
    expect(titles(f).length).toBe(3);
  });

  it('montre les créneaux libres et occupés', () => {
    const f = TestBed.createComponent(OffersPage);
    http.expectOne(API + '/offers').flush([offer(1, 'a', 1, 30)]);
    click(f, 'button', 'Voir les créneaux');
    http.expectOne(API + '/coaches/a/schedule').flush([slot(1, false), slot(2, true)]);
    expect(text(f)).toContain('1 libre(s)');
    expect(text(f)).toContain('1 occupé(s)');
    expect((f.nativeElement as HTMLElement).querySelector('.slot-row.taken button')).toBeNull();
  });

  it('ouvre les créneaux dans une fenêtre, que Échap ou la croix referme', () => {
    const f = TestBed.createComponent(OffersPage);
    const box = () => { f.detectChanges(); return (f.nativeElement as HTMLElement).querySelector('.modal-backdrop [role=dialog]'); };
    http.expectOne(API + '/offers').flush([offer(1, 'a', 1, 30)]);
    expect(box()).toBeNull();
    for (const shut of [() => document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' })), () => click(f, '.modal button', '✖')]) {
      click(f, 'button', 'Voir les créneaux');
      expect(box()?.textContent).toContain('Chargement');
      http.expectOne(API + '/coaches/a/schedule').flush([]);
      expect(box()?.textContent).toContain('Aucun créneau');
      shut();
      expect(box()).toBeNull();
    }
  });
});

describe('Mes réservations', () => {
  it('une séance terminée peut être notée une seule fois', () => {
    const f = TestBed.createComponent(MyBookingsPage);
    http.expectOne(API + '/bookings/me').flush([booking(1, 'COMPLETED', 'PAID'), booking(2, 'PENDING', 'UNPAID')]);
    expect(text(f)).toContain('nom-a');
    click(f, 'button', 'Noter'); f.detectChanges();
    (f.nativeElement as HTMLElement).querySelectorAll<HTMLElement>('.star')[3].click();
    click(f, 'button', "Envoyer l'avis");
    const req = http.expectOne(API + '/bookings/1/feedback');
    expect(req.request.body).toEqual({ rating: 4, comment: '' });
    req.flush({}, { status: 409, statusText: 'Conflict' });
    expect(text(f)).toContain('Tu as déjà noté cette séance.');
    expect(text(f)).toContain('Avis envoyé');
  });
});

describe('Paiement simulé', () => {
  const today = new Date(2026, 11, 29);

  it('met en forme et vérifie la carte de test', () => {
    expect(formatNumber('4242-42424242 4242999')).toBe('4242 4242 4242 4242');
    expect([formatExpiry('1'), formatExpiry('12'), formatExpiry('1230')]).toEqual(['1', '12', '12 / 30']);
    expect(checkTestCard('4242 4242 4242 4242', '12 / 26', '123', today)).toEqual({ method: 'pm_card_visa' });   // fin du mois en cours
    expect(checkTestCard('4000 0000 0000 0002', '01 / 30', '123', today)).toEqual({ method: 'pm_card_chargeDeclined' });
    const refused: [string, string, string, string][] = [
      ['4242 4242', '12 / 30', '123', 'incomplet'], ['5555 5555 5555 4444', '12 / 30', '123', 'carte de test'],
      ['4242 4242 4242 4242', '13 / 30', '123', 'expiration'], ['4242 4242 4242 4242', '11 / 26', '123', 'expirée'],
      ['4242 4242 4242 4242', '12 / 30', '12', 'CVC']];
    for (const [n, e, c, message] of refused) expect((checkTestCard(n, e, c, today) as { error: string }).error).toContain(message);
  });

  it("n'envoie jamais le numéro de la carte", () => {
    const f = TestBed.createComponent(MyBookingsPage);
    http.expectOne(API + '/bookings/me').flush([booking(2, 'PENDING', 'UNPAID')]);
    click(f, 'td button', 'Payer'); f.detectChanges();
    const type = (id: string, value: string) => {
      const input = (f.nativeElement as HTMLElement).querySelector<HTMLInputElement>(id)!;
      input.value = value; input.dispatchEvent(new Event('input')); f.detectChanges();
    };
    type('#card-number', '5555555555554444'); type('#card-expiry', '1240'); type('#card-cvc', '123');
    click(f, '.modal-box button', 'Payer 30');
    expect(text(f)).toContain('pas une vraie carte');
    http.expectNone((r) => r.method !== 'GET');
    type('#card-number', '4242424242424242');
    click(f, '.modal-box button', 'Payer 30');
    const req = http.expectOne((r) => r.method !== 'GET');
    expect(JSON.stringify(req.request.body)).toContain('pm_card_visa');
    expect(req.request.url + JSON.stringify(req.request.body)).not.toContain('4242');
  });
});

describe('Espace coach', () => {
  it('les cartes filtrent les réservations et les avis portent un nom', () => {
    const f = TestBed.createComponent(CoachPage);
    http.expectOne(API + '/bookings/coach').flush([booking(1, 'PENDING', 'PAID'), booking(2, 'CONFIRMED', 'PAID'), booking(3, 'PENDING', 'UNPAID')]);
    http.expectOne(API + '/offers').flush([]);
    http.match((r) => r.url.endsWith('/schedule')).forEach((r) => r.flush([slot(2, true), slot(5, false)]));
    http.match((r) => r.url.endsWith('/feedbacks')).forEach((r) => r.flush({ averageRating: 4, count: 1, feedbacks: [{ playerId: 'p', playerName: 'yacine', rating: 4, comment: '' }] }));
    expect(text(f)).toContain('yacine');
    click(f, '.stat', 'À confirmer'); f.detectChanges();
    const rows = (f.nativeElement as HTMLElement).querySelectorAll('tbody tr');
    expect(rows.length).toBe(1);
    expect(rows[0].textContent).toContain('Séance 1');
  });
});
