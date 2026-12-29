import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from '../../environments/environment';
import { ViewerCount } from '../models/api.models';
import { AuthService } from '../core/auth.service';

@Injectable({ providedIn: 'root' })
export class ViewerApi {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private url = (id: string, action: string) => `${environment.apiUrl}/streams/${id}/viewers/${action}`;

  join(id: string) { return this.http.post<ViewerCount>(this.url(id, 'join'), null); }
  count(id: string) { return this.http.get<ViewerCount>(this.url(id, 'count')); }

  /** keepalive lets the request finish while the tab is closing. */
  leave(id: string): void {
    const token = this.auth.currentToken;
    if (!token) return;
    void fetch(this.url(id, 'leave'), {
      method: 'POST',
      keepalive: true,
      headers: { Authorization: `Bearer ${token}` },
    }).catch(() => undefined);
  }
}
