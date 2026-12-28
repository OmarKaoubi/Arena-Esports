import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { config } from './config';
import { Match, MatchForm, MatchStatus, Page, Rating, Stats, Tournament, TournamentForm, TournamentStatus } from './models';

function params(o: Record<string, string | number | null | undefined>): HttpParams {
  let p = new HttpParams();
  for (const [k, v] of Object.entries(o)) if (v !== null && v !== undefined && v !== '') p = p.set(k, String(v));
  return p;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = config.apiUrl;

  stats(): Observable<Stats> {
    return this.http.get<Stats>(`${this.base}/stats`);
  }

  // ----- tournois -----
  tournaments(o: { status?: TournamentStatus | ''; q?: string; page?: number; size?: number }): Observable<Page<Tournament>> {
    return this.http.get<Page<Tournament>>(`${this.base}/tournaments`, { params: params(o) });
  }
  tournament(id: number) { return this.http.get<Tournament>(`${this.base}/tournaments/${id}`); }
  createTournament(f: TournamentForm) { return this.http.post<Tournament>(`${this.base}/tournaments`, f); }
  tournamentAction(id: number, action: 'open' | 'finish' | 'cancel') {
    return this.http.put<Tournament>(`${this.base}/tournaments/${id}/${action}`, {});
  }

  // ----- matchs -----
  matches(o: { tournamentId?: number | null; status?: MatchStatus | ''; page?: number; size?: number }): Observable<Page<Match>> {
    return this.http.get<Page<Match>>(`${this.base}/matches`, { params: params(o) });
  }
  createMatch(f: MatchForm) { return this.http.post<Match>(`${this.base}/matches`, f); }
  matchAction(id: number, action: 'start' | 'cancel') { return this.http.put<Match>(`${this.base}/matches/${id}/${action}`, {}); }
  finishMatch(id: number, firstPlayerScore: number, secondPlayerScore: number) {
    return this.http.put<Match>(`${this.base}/matches/${id}/finish`, { firstPlayerScore, secondPlayerScore });
  }

  // ----- classement ELO -----
  leaderboard(gameId: number, limit = 50) {
    return this.http.get<Rating[]>(`${this.base}/ratings`, { params: params({ gameId, limit }) });
  }
}
