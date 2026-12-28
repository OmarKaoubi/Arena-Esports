import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="card small">
      @if (auth.isLoggedIn()) {
        <h2>Connectée : {{ auth.username }}</h2>
        <p>Rôles : {{ auth.roles().join(', ') }}</p>
        <button (click)="logout()">Déconnexion</button>
      } @else {
        <h2>🔐 Connexion</h2>
        <input [(ngModel)]="username" placeholder="player1 ou admin1">
        <input [(ngModel)]="password" type="password" placeholder="Mot de passe">
        <button (click)="login()">Se connecter</button>
        @if (error()) { <p class="error">{{ error() }}</p> }
      }
    </div>
  `
})
export class LoginPage {
  auth = inject(AuthService);
  private router = inject(Router);
  username = 'player1';
  password = '';
  error = signal('');

  login() {
    this.auth.login(this.username, this.password).subscribe({
      next: () => this.router.navigate(['/store']),
      error: () => this.error.set('Identifiants incorrects')
    });
  }
  logout() {
    this.auth.logout();
    this.router.navigate(['/store']);
  }
}
