import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ApiService } from './api.service';
import { AuthService } from './auth.service';
import { PLATFORM } from './config';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly api = inject(ApiService);
  protected readonly auth = inject(AuthService);
  protected readonly sites = PLATFORM;

  constructor() {
    if (!this.auth.isLoggedIn()) return;
    this.api.getWallet(this.auth.playerId()).subscribe({ error: () => undefined });
    this.api.player(this.auth.playerId()).subscribe(p => { if (p) this.auth.displayName.set(p.displayName); });
  }
}
