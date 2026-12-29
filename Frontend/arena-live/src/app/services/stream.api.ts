import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { EMPTY, Observable, expand, map, reduce } from 'rxjs';
import { environment } from '../../environments/environment';
import { BroadcastInfo, PageResponse, StreamCreated, StreamRequest, StreamResponse, StreamStatus, StreamSummary } from '../models/api.models';

export interface StreamQuery {
  status?: StreamStatus;
  gameCode?: string;
  q?: string;
  sort?: 'recent' | 'viewers';
  page?: number;
  size?: number;
}

/** Follows the pages of a list endpoint until the end. */
function allPages<T>(load: (page: number) => Observable<PageResponse<T>>): Observable<T[]> {
  return load(0).pipe(
    expand((r) => (r.page + 1 < r.totalPages ? load(r.page + 1) : EMPTY)),
    reduce((all, r) => all.concat(r.items), [] as T[]),
  );
}

function params(values: object): HttpParams {
  let result = new HttpParams();
  for (const [key, value] of Object.entries(values)) {
    if (value !== undefined && value !== null && value !== '') result = result.set(key, String(value));
  }
  return result;
}

@Injectable({ providedIn: 'root' })
export class StreamApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/streams`;

  list(query: StreamQuery = {}) {
    return this.http.get<PageResponse<StreamSummary>>(this.base, { params: params(query) });
  }

  allLive() {
    return allPages((page) => this.list({ status: 'LIVE', sort: 'viewers', page, size: 50 }));
  }

  get(id: string) { return this.http.get<StreamResponse>(`${this.base}/${id}`); }

  mine() {
    return allPages((page) =>
      this.http.get<PageResponse<StreamResponse>>(`${this.base}/my-streams`, { params: params({ page, size: 50 }) }),
    );
  }

  create(body: StreamRequest) { return this.http.post<StreamCreated>(this.base, body); }
  update(id: string, body: StreamRequest) { return this.http.put<StreamResponse>(`${this.base}/${id}`, body); }
  start(id: string) { return this.http.post<StreamResponse>(`${this.base}/${id}/start`, null); }
  stop(id: string) { return this.http.post<StreamResponse>(`${this.base}/${id}/stop`, null); }

  /** OBS settings of a native stream (owner only). */
  broadcast(id: string) { return this.http.get<BroadcastInfo>(`${this.base}/${id}/broadcast`); }
  regenerateKey(id: string) { return this.http.post<BroadcastInfo>(`${this.base}/${id}/broadcast/key`, null); }

  /** Number of records including deleted ones (admin only). */
  adminTotal() {
    return this.http
      .get<PageResponse<StreamResponse>>(`${environment.apiUrl}/admin/streams`, { params: params({ size: 1 }) })
      .pipe(map((r) => r.totalElements));
  }

  adminDelete(id: string) { return this.http.delete<void>(`${environment.apiUrl}/admin/streams/${id}`); }
}
