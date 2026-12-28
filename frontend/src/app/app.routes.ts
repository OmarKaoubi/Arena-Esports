import { Routes } from '@angular/router';
import { LoginPage } from './pages/login.page';
import { StorePage } from './pages/store.page';
import { InventoryPage } from './pages/inventory.page';
import { AdminPage } from './pages/admin.page';
import { HistoryPage } from './pages/history.page';
import { authGuard } from './auth.guard';
import { HomePage } from './pages/home.page';

export const routes: Routes = [
  { path: '', component: HomePage, canActivate: [authGuard] },
  { path: 'login', component: LoginPage },
  { path: 'store', component: StorePage },
  { path: 'inventory', component: InventoryPage },
  { path: 'history', component: HistoryPage },
  { path: 'admin', component: AdminPage },
];
