import { Routes } from '@angular/router';
import { ApplicationsComponent } from './pages/applications/applications.component';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { CommunicationsComponent } from './pages/communications/communications.component';
import { OffersComponent } from './pages/offers/offers.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: 'dashboard', component: DashboardComponent },
  { path: 'offres', component: OffersComponent },
  { path: 'candidatures', component: ApplicationsComponent },
  { path: 'communications', component: CommunicationsComponent },
  { path: '**', redirectTo: 'dashboard' },
];
