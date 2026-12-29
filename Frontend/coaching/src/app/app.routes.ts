import { Routes } from '@angular/router';
import { OffersPage } from './coaching/offers.page';
import { MyBookingsPage } from './coaching/my-bookings.page';
import { CoachPage } from './coaching/coach.page';
import { roleGuard } from './auth/role.guard';

export const routes: Routes = [
  { path: '', component: OffersPage, title: 'Offres de coaching' },
  { path: 'mes-reservations', component: MyBookingsPage, canActivate: [roleGuard('PLAYER')], title: 'Mes réservations' },
  { path: 'coach', component: CoachPage, canActivate: [roleGuard('COACH')], title: 'Espace coach' },
  { path: '**', redirectTo: '' },
];
