import { Routes } from '@angular/router';
import { adminGuard, authGuard } from './auth.guard';
import { HomePage } from './pages/home.page';
import { StorePage } from './pages/store.page';
import { InventoryPage } from './pages/inventory.page';
import { AdminPage } from './pages/admin.page';
import { HistoryPage } from './pages/history.page';

export const routes: Routes = [
  { path: '', component: HomePage, pathMatch: 'full', title: 'Accueil · Boutique Arena' },
  { path: 'store', component: StorePage, title: 'Boutique Arena' },
  { path: 'inventory', component: InventoryPage, canActivate: [authGuard], title: 'Mon inventaire · Boutique Arena' },
  { path: 'history', component: HistoryPage, canActivate: [authGuard], title: 'Mes coins · Boutique Arena' },
  { path: 'admin', component: AdminPage, canActivate: [adminGuard], title: 'Admin · Boutique Arena' },
  { path: '**', redirectTo: '' },
];
