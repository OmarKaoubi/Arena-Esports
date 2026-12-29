import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { isAdmin, loggedIn, login } from './auth';
import { ActivityComponent } from './pages/activity/activity.component';
import { ApplicationsComponent } from './pages/applications/applications.component';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { OffersComponent } from './pages/offers/offers.component';

/** Candidatures : il faut un compte (toujours vrai en mode libre). */
const account: CanActivateFn = (_route, state) => {
  if (loggedIn()) return true;
  login(state.url);
  return false;
};

/** Activité : les événements de tout le monde, réservés à l'administrateur (visible en mode libre). */
const adminOnly: CanActivateFn = (route, state) => account(route, state) && (isAdmin() || inject(Router).parseUrl('/dashboard'));

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: 'dashboard', component: DashboardComponent },
  { path: 'offres', component: OffersComponent },
  { path: 'candidatures', component: ApplicationsComponent, canActivate: [account] },
  { path: 'activite', component: ActivityComponent, canActivate: [adminOnly] },
  { path: 'communications', redirectTo: 'activite' },
  { path: '**', redirectTo: 'dashboard' },
];
