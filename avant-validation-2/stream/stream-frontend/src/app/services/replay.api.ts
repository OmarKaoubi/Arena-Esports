import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from '../../environments/environment';
import { ReplayRequest, ReplayResponse } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class ReplayApi {
  private readonly http = inject(HttpClient);

  list(streamId: string) {
    return this.http.get<ReplayResponse[]>(`${environment.apiUrl}/streams/${streamId}/replays`);
  }
  add(streamId: string, body: ReplayRequest) {
    return this.http.post<ReplayResponse>(`${environment.apiUrl}/streams/${streamId}/replays`, body);
  }
  update(id: string, body: ReplayRequest) {
    return this.http.put<ReplayResponse>(`${environment.apiUrl}/replays/${id}`, body);
  }
  delete(id: string) {
    return this.http.delete<void>(`${environment.apiUrl}/replays/${id}`);
  }
}
