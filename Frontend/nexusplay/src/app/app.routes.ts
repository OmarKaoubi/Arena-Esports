import { inject } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { AuthService } from './core/auth.service';

/** Page réservée à l'administrateur : les autres sont renvoyés au dashboard. */
const adminOnly = () => inject(AuthService).isAdmin() || inject(Router).parseUrl('/dashboard');

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: 'dashboard', title: 'Dashboard · NexusPlay', loadComponent: () => import('./pages/dashboard/dashboard').then(m => m.Dashboard) },
  { path: 'games', title: 'Jeux · NexusPlay', loadComponent: () => import('./pages/games/games').then(m => m.Games) },
  { path: 'games/:slug', title: 'Jeu · NexusPlay', loadComponent: () => import('./pages/game-detail/game-detail').then(m => m.GameDetail) },
  { path: 'news', title: 'Actualités et guides · NexusPlay', loadComponent: () => import('./pages/news/news').then(m => m.News) },
  { path: 'news/:id', title: 'Article · NexusPlay', loadComponent: () => import('./pages/article/article').then(m => m.ArticlePage) },
  { path: 'tournaments', title: 'Tournois · NexusPlay', loadComponent: () => import('./pages/tournaments/tournaments').then(m => m.Tournaments) },
  { path: 'tournaments/:id', title: 'Tournoi · NexusPlay', loadComponent: () => import('./pages/tournament-detail/tournament-detail').then(m => m.TournamentDetail) },
  { path: 'matches', title: 'Matchs · NexusPlay', loadComponent: () => import('./pages/matches/matches').then(m => m.Matches) },
  { path: 'leaderboard', title: 'Classement · NexusPlay', loadComponent: () => import('./pages/leaderboard/leaderboard').then(m => m.Leaderboard) },
  { path: 'players', title: 'Joueurs · NexusPlay', loadComponent: () => import('./pages/players/players').then(m => m.Players) },
  { path: 'players/:id', title: 'Profil · NexusPlay', loadComponent: () => import('./pages/player-detail/player-detail').then(m => m.PlayerDetail) },
  { path: 'admin/users', title: 'Utilisateurs · NexusPlay', canActivate: [adminOnly], loadComponent: () => import('./pages/admin-users/admin-users').then(m => m.AdminUsers) },
  { path: '**', redirectTo: 'dashboard' },
];
