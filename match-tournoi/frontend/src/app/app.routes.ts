import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: 'dashboard', title: 'Dashboard · Arena', loadComponent: () => import('./pages/dashboard/dashboard').then(m => m.Dashboard) },
  { path: 'tournaments', title: 'Tournois · Arena', loadComponent: () => import('./pages/tournaments/tournaments').then(m => m.Tournaments) },
  { path: 'tournaments/:id', title: 'Tournoi · Arena', loadComponent: () => import('./pages/tournament-detail/tournament-detail').then(m => m.TournamentDetail) },
  { path: 'matches', title: 'Matchs · Arena', loadComponent: () => import('./pages/matches/matches').then(m => m.Matches) },
  { path: 'leaderboard', title: 'Classement · Arena', loadComponent: () => import('./pages/leaderboard/leaderboard').then(m => m.Leaderboard) },
  { path: '**', redirectTo: 'dashboard' },
];
