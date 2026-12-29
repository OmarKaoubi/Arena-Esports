import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { config } from './auth';
import {
  Application,
  ApplicationRequest,
  EventEntry,
  Opening,
  OpeningRequest,
  PartnerResult,
  PlayerStats,
} from './models';

@Injectable({ providedIn: 'root' })
export class RecruitmentService {
  private http = inject(HttpClient);
  private base = config.apiUrl;

  // ---- Offres ----
  getOpenings(): Observable<Opening[]> {
    return this.http.get<Opening[]>(`${this.base}/openings`);
  }
  createOpening(body: OpeningRequest): Observable<Opening> {
    return this.http.post<Opening>(`${this.base}/openings`, body);
  }
  updateOpening(id: number, body: OpeningRequest): Observable<Opening> {
    return this.http.put<Opening>(`${this.base}/openings/${id}`, body);
  }
  closeOpening(id: number): Observable<Opening> {
    return this.http.put<Opening>(`${this.base}/openings/${id}/close`, {});
  }
  deleteOpening(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/openings/${id}`);
  }

  // ---- Candidatures ----
  getApplications(): Observable<Application[]> {
    return this.http.get<Application[]>(`${this.base}/applications`);
  }
  apply(body: ApplicationRequest): Observable<Application> {
    return this.http.post<Application>(`${this.base}/applications`, body);
  }
  accept(id: number): Observable<Application> {
    return this.http.put<Application>(`${this.base}/applications/${id}/accept`, {});
  }
  reject(id: number): Observable<Application> {
    return this.http.put<Application>(`${this.base}/applications/${id}/reject`, {});
  }
  withdraw(id: number): Observable<Application> {
    return this.http.put<Application>(`${this.base}/applications/${id}/withdraw`, {});
  }
  deleteApplication(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/applications/${id}`);
  }

  // ---- Communications avec les autres microservices ----
  /** Asynchrone : derniers événements RabbitMQ publiés / reçus. */
  getEvents(): Observable<EventEntry[]> {
    return this.http.get<EventEntry[]>(`${this.base}/recruitment/events`);
  }
  /** Synchrone (Feign) : tournoi (match-tournament) et coaching. */
  getEcosystem(openingId: number): Observable<Record<string, PartnerResult>> {
    return this.http.get<Record<string, PartnerResult>>(`${this.base}/openings/${openingId}/ecosystem`);
  }
  /**
   * Résultats d'un joueur, un jeu par ligne. Dans la plateforme : le classement, qui a tout l'historique et l'ELO.
   * Seul : les stats de Recruitment, alimentées par l'événement match.finished.
   */
  getPlayerStats(playerId: string): Observable<PlayerStats[]> {
    const id = encodeURIComponent(playerId);
    return this.http.get<PlayerStats[]>(`${this.base}/${config.sites ? `ratings/players/${id}/all` : `recruitment/stats/players/${id}`}`);
  }
}
