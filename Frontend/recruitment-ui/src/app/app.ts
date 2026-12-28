import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { config, logout, mainRole, username } from './auth';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  secured = config.securityEnabled;
  user = username();
  role = mainRole();
  initial = (this.user || '?').charAt(0).toUpperCase();
  logout = logout;
}
