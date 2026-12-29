import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { CoachPage } from './coach.page';
import { MyBookingsPage } from './my-bookings.page';
import { OffersPage } from './offers.page';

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
