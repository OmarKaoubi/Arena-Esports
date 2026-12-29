import { HttpClient, HttpContext, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { config } from './config';
import { SILENT } from './interceptors';
import { AdminUser, Article, ArticleForm, ArticleKind, CoachingOffer, EquippedItem, Game, GameItem, LiveStream, NotificationPage, Match, MatchForm, MatchStatus, Me, Page, Player, PlayerProfile, ProfileForm, Rating, Stats, Tournament, TournamentForm, TournamentStatus, UserStatus } from './models';

function params(o: Record<string, string | number | null | undefined>): HttpParams {
  let p = new HttpParams();
  for (const [k, v] of Object.entries(o)) if (v !== null && v !== undefined && v !== '') p = p.set(k, String(v));
  return p;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = config.apiUrl;

  me(): Observable<Me> { return this.http.get<Me>(`${this.base}/me`); }
  /** Modifie son propre profil (tous les rôles connectés). */
  updateMe(f: ProfileForm): Observable<Me> { return this.http.put<Me>(`${this.base}/me`, f); }
  // ----- notifications de l'utilisateur connecté -----
  notifications(): Observable<NotificationPage> { return this.http.get<NotificationPage>(`${this.base}/me/notifications`); }
  markNotificationRead(id: number) { return this.http.put<void>(`${this.base}/me/notifications/${id}/read`, {}); }
  markAllNotificationsRead() { return this.http.put<void>(`${this.base}/me/notifications/read-all`, {}); }
  stats(): Observable<Stats> { return this.http.get<Stats>(`${this.base}/stats`); }

  // ----- administration des comptes (rôle ADMIN) -----
  adminUsers(o: { q?: string; status?: UserStatus | ''; page?: number; size?: number }): Observable<Page<AdminUser>> {
    return this.http.get<Page<AdminUser>>(`${this.base}/admin/users`, { params: params(o) });
  }
  blockUser(id: string) { return this.http.put<AdminUser>(`${this.base}/admin/users/${id}/block`, {}); }
  unblockUser(id: string) { return this.http.put<AdminUser>(`${this.base}/admin/users/${id}/unblock`, {}); }
  deleteUser(id: string) { return this.http.delete<AdminUser>(`${this.base}/admin/users/${id}`); }

  // ----- joueurs -----
  players(o: { q?: string; page?: number; size?: number }): Observable<Page<Player>> {
    return this.http.get<Page<Player>>(`${this.base}/players`, { params: params(o) });
  }
  player(id: string) { return this.http.get<PlayerProfile>(`${this.base}/players/${id}`); }

  // ----- jeux, actualités et guides -----
  games() { return this.http.get<Game[]>(`${this.base}/games`); }
  game(slug: string) { return this.http.get<Game>(`${this.base}/games/${encodeURIComponent(slug)}`); }
  gameItems(id: number) { return this.http.get<GameItem[]>(`${this.base}/games/${id}/items`); }
  updateGame(g: Game) { return this.http.put<Game>(`${this.base}/games/${g.id}`, { ...g, categories: g.categories.join(',') }); }
  articles(o: { kind?: ArticleKind | ''; gameId?: number | null; page?: number; size?: number }): Observable<Page<Article>> {
    return this.http.get<Page<Article>>(`${this.base}/articles`, { params: params(o) });
  }
  article(id: number) { return this.http.get<Article>(`${this.base}/articles/${id}`); }
  createArticle(f: ArticleForm) { return this.http.post<Article>(`${this.base}/articles`, f); }
  deleteArticle(id: number) { return this.http.delete<void>(`${this.base}/articles/${id}`); }

  // ----- tournois -----
  tournaments(o: { status?: TournamentStatus | ''; gameId?: number | null; q?: string; page?: number; size?: number }): Observable<Page<Tournament>> {
    return this.http.get<Page<Tournament>>(`${this.base}/tournaments`, { params: params(o) });
  }
  tournament(id: number) { return this.http.get<Tournament>(`${this.base}/tournaments/${id}`); }
  createTournament(f: TournamentForm) { return this.http.post<Tournament>(`${this.base}/tournaments`, f); }
  tournamentAction(id: number, action: 'open' | 'finish' | 'cancel') {
    return this.http.put<Tournament>(`${this.base}/tournaments/${id}/${action}`, {});
  }
  deleteTournament(id: number) { return this.http.delete<void>(`${this.base}/tournaments/${id}`); }

  participants(id: number) { return this.http.get<Player[]>(`${this.base}/tournaments/${id}/participants`); }
  register(id: number) { return this.http.post<Tournament>(`${this.base}/tournaments/${id}/register`, {}); }
  unregister(id: number) { return this.http.delete<Tournament>(`${this.base}/tournaments/${id}/register`); }
  addParticipant(id: number, playerId: string) { return this.http.post<Tournament>(`${this.base}/tournaments/${id}/participants/${playerId}`, {}); }
  removeParticipant(id: number, playerId: string) { return this.http.delete<Tournament>(`${this.base}/tournaments/${id}/participants/${playerId}`); }
  generateBracket(id: number) { return this.http.post<Match[]>(`${this.base}/tournaments/${id}/bracket`, {}); }
  nextRound(id: number) { return this.http.post<Match[]>(`${this.base}/tournaments/${id}/next-round`, {}); }

  // ----- matchs -----
  matches(o: { tournamentId?: number | null; status?: MatchStatus | ''; playerId?: string | null; page?: number; size?: number }): Observable<Page<Match>> {
    return this.http.get<Page<Match>>(`${this.base}/matches`, { params: params(o) });
  }
  createMatch(f: MatchForm) { return this.http.post<Match>(`${this.base}/matches`, f); }
  matchAction(id: number, action: 'start' | 'cancel') { return this.http.put<Match>(`${this.base}/matches/${id}/${action}`, {}); }
  finishMatch(id: number, firstPlayerScore: number, secondPlayerScore: number) {
    return this.http.put<Match>(`${this.base}/matches/${id}/finish`, { firstPlayerScore, secondPlayerScore });
  }
  deleteMatch(id: number) { return this.http.delete<void>(`${this.base}/matches/${id}`); }

  // ----- microservice Stream -----
  /** Directs en cours, les plus regardés d'abord. Liste vide si le Stream est arrêté : les autres pages n'en dépendent pas. */
  liveStreams(o: { streamerId?: string; size?: number } = {}): Observable<LiveStream[]> {
    return this.http.get<{ items: LiveStream[] }>(`${this.base}/streams`, {
      params: params({ status: 'LIVE', sort: 'viewers', ...o }),
      context: new HttpContext().set(SILENT, true),
    }).pipe(map(p => p.items), catchError(() => of([])));
  }
  /** Le Stream connaît le nom du compte (@pseudo) : ici on affiche le nom choisi dans le profil joueur. */
  liveStreamsWithNames(size: number): Observable<LiveStream[]> {
    const context = new HttpContext().set(SILENT, true);
    return this.liveStreams({ size }).pipe(switchMap(list => list.length ? forkJoin(list.map(s =>
      this.http.get<PlayerProfile>(`${this.base}/players/${s.streamerId}`, { context }).pipe(
        map(p => ({ ...s, streamerName: p.displayName })), catchError(() => of(s))))) : of(list)));
  }

  // ----- microservice Coaching -----
  /** Offres d'un coach. Liste vide si le Coaching est arrêté : les autres pages n'en dépendent pas. */
  coachingOffers(coachId: string): Observable<CoachingOffer[]> {
    return this.http.get<CoachingOffer[]>(`${this.base}/coaching/offers`, {
      params: params({ coachId }), context: new HttpContext().set(SILENT, true),
    }).pipe(catchError(() => of([])));
  }

  // ----- microservice Store (boutique) -----
  /** Objets équipés par un joueur. Liste vide si la boutique est arrêtée. */
  equippedItems(playerId: string): Observable<EquippedItem[]> {
    return this.http.get<EquippedItem[]>(`${this.base}/inventory/player/${encodeURIComponent(playerId)}/equipped`, {
      context: new HttpContext().set(SILENT, true),
    }).pipe(catchError(() => of([])));
  }

  // ----- classement ELO -----
  leaderboard(gameId: number, limit = 50) {
    return this.http.get<Rating[]>(`${this.base}/ratings`, { params: params({ gameId, limit }) });
  }
}
