import { Routes } from '@angular/router';
import { requireRole } from './guards/auth.guards';

const creator = requireRole('PLAYER', 'ADMIN');
const admin = requireRole('ADMIN');

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'streams' },
  { path: 'streams', title: 'Discover | Arena Live', loadComponent: () => import('./features/discover/discover').then((m) => m.Discover) },
  { path: 'streams/:id', title: 'Watch | Arena Live', loadComponent: () => import('./features/watch/watch').then((m) => m.WatchPage) },
  { path: 'streams/:id/replays', title: 'Replays | Arena Live', loadComponent: () => import('./features/replays/replays').then((m) => m.Replays) },
  { path: 'dashboard', title: 'Dashboard | Arena Live', canActivate: [creator], loadComponent: () => import('./features/dashboard/overview').then((m) => m.Overview) },
  { path: 'dashboard/streams', title: 'My streams | Arena Live', canActivate: [creator], loadComponent: () => import('./features/dashboard/my-streams').then((m) => m.MyStreams) },
  { path: 'dashboard/streams/new', title: 'New stream | Arena Live', canActivate: [creator], loadComponent: () => import('./features/dashboard/stream-editor').then((m) => m.StreamEditor) },
  { path: 'dashboard/streams/:id/edit', title: 'Edit stream | Arena Live', canActivate: [creator], loadComponent: () => import('./features/dashboard/stream-editor').then((m) => m.StreamEditor) },
  { path: 'dashboard/streams/:id/broadcast', title: 'OBS setup | Arena Live', canActivate: [creator], loadComponent: () => import('./features/dashboard/broadcast').then((m) => m.BroadcastPage) },
  { path: 'dashboard/replays', title: 'My replays | Arena Live', canActivate: [creator], loadComponent: () => import('./features/dashboard/my-replays').then((m) => m.MyReplays) },
  { path: 'admin', title: 'Admin | Arena Live', canActivate: [admin], loadComponent: () => import('./features/admin/admin').then((m) => m.Admin) },
  { path: 'admin/streams/:id', title: 'Moderate chat | Arena Live', canActivate: [admin], loadComponent: () => import('./features/admin/moderation').then((m) => m.ModerationPage) },
  { path: 'forbidden', title: 'No access | Arena Live', loadComponent: () => import('./features/errors/errors').then((m) => m.Forbidden) },
  { path: '**', title: 'Not found | Arena Live', loadComponent: () => import('./features/errors/errors').then((m) => m.NotFound) },
];
