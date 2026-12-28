import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { tap } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);

  login(username: string, password: string) {
    const body = new HttpParams()
      .set('grant_type', 'password')
      .set('client_id', 'esport-frontend')
      .set('username', username)
      .set('password', password);
    return this.http.post<any>('/realms/esport/protocol/openid-connect/token', body).pipe(
      tap(res => {
        localStorage.setItem('token', res.access_token);
        localStorage.setItem('username', username);
      })
    );
  }

  logout() { localStorage.clear(); }
  get token() { return localStorage.getItem('token'); }
  get username() { return localStorage.getItem('username'); }
  isLoggedIn() { return !!this.token; }

  roles(): string[] {
    const t = this.token;
    if (!t) return [];
    const payload = JSON.parse(atob(t.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    return payload.realm_access?.roles ?? [];
  }
  isAdmin() { return this.roles().includes('ADMIN'); }

  playerId(): number { return this.username === 'admin1' ? 2 : 1; }
}
