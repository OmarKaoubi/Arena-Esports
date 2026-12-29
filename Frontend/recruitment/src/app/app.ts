import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { config, isAdmin, loggedIn, login, logout, mainRole } from './auth';
import { PlatformService } from './platform.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  secured = config.securityEnabled;
  loggedIn = loggedIn();
  admin = loggedIn() && isAdmin();
  platform = inject(PlatformService);
  user = this.platform.myName;
  role = mainRole();
  initial = computed(() => (this.user() || '?').charAt(0).toUpperCase());
  login = login;
  logout = logout;
}
