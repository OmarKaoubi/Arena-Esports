export type TournamentStatus = 'DRAFT' | 'OPEN' | 'IN_PROGRESS' | 'FINISHED' | 'CANCELLED';
export type MatchStatus = 'SCHEDULED' | 'LIVE' | 'FINISHED' | 'CANCELLED';

export interface Player {
  id: string;
  username: string;
  displayName: string;
}

export interface Me extends Player {
  bio: string | null;
  roles: string[];
}

export type UserStatus = 'ACTIVE' | 'BLOCKED' | 'DELETED';

export interface AdminUser {
  id: string;
  username: string;
  displayName: string;
  email: string | null;
  status: UserStatus;
  createdAt: string;
}

export interface ProfileForm {
  displayName: string;
  bio: string;
}

export interface PlayerProfile {
  id: string;
  username: string;
  displayName: string;
  bio: string | null;
  memberSince: string;
  tournamentsJoined: number;
  ratings: Rating[];
}

export interface Tournament {
  id: number;
  name: string;
  gameId: number;
  startDate: string | null;
  endDate: string | null;
  maxParticipants: number | null;
  status: TournamentStatus;
  participantCount: number;
  registered: boolean;
}

export interface Match {
  id: number;
  tournamentId: number | null;
  tournamentName: string | null;
  gameId: number;
  firstPlayerId: string;
  firstPlayerName: string;
  secondPlayerId: string;
  secondPlayerName: string;
  firstPlayerScore: number | null;
  secondPlayerScore: number | null;
  winnerId: string | null;
  round: number | null;
  scheduledAt: string | null;
  status: MatchStatus;
}

export interface Rating {
  playerId: string;
  playerName: string;
  gameId: number;
  elo: number;
  matchesPlayed: number;
  wins: number;
  losses: number;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Stats {
  tournaments: number;
  matches: number;
  players: number;
  tournamentsByStatus: Record<string, number>;
  matchesByStatus: Record<string, number>;
}

export interface TournamentForm {
  name: string;
  gameId: number;
  startDate: string | null;
  endDate: string | null;
  maxParticipants: number | null;
}

export interface MatchForm {
  tournamentId: number | null;
  gameId: number;
  firstPlayerId: string;
  secondPlayerId: string;
  round: number | null;
  scheduledAt?: string | null;
}

export interface AppNotification {
  id: number;
  type: 'TOURNAMENT_STARTS_TOMORROW' | 'TOURNAMENT_STARTS_SOON' | 'STREAM_STARTED'
    | 'COACHING_BOOKED' | 'COACHING_CONFIRMED' | 'COACHING_COMPLETED' | 'COACHING_CANCELLED' | 'COACHING_CANCELLED_BY_PLAYER'
    | 'APPLICATION_RECEIVED' | 'APPLICATION_ACCEPTED';
  tournamentId: number | null;
  /** Direct concerné (STREAM_STARTED). */
  streamId: string | null;
  title: string;
  message: string;
  createdAt: string;
  read: boolean;
}

/** Direct du microservice Stream. streamerId = identifiant du joueur (même compte Keycloak). */
export interface LiveStream {
  id: string;
  streamerId: string;
  streamerName: string;
  title: string;
  gameName: string;
  viewerCount: number;
}

/** Objet de la boutique équipé par un joueur (microservice Store). */
export interface EquippedItem {
  id: number;
  name: string;
  description: string;
  type: 'SKIN' | 'BADGE' | 'EMOTE' | 'AVATAR_FRAME';
  imageUrl: string | null;
}

/** Offre du microservice Coaching. coachId = identifiant du joueur (même compte Keycloak). */
export interface CoachingOffer {
  id: number;
  coachId: string;
  gameId: number;
  title: string;
  price: number;
}

export interface NotificationPage {
  unread: number;
  items: AppNotification[];
}

export interface Game {
  id: number;
  slug: string;
  name: string;
  publisher: string;
  developer: string;
  releaseYear: number;
  categories: string[];
  teamFormat: string;
  tagline: string;
  description: string;
  logoUrl: string | null;
  coverUrl: string | null;
  bannerUrl: string | null;
  backgroundUrl: string | null;
  accent: string;
  officialUrl: string | null;
  /** Faux : retiré du catalogue, plus de nouveau tournoi. */
  active: boolean;
  tournaments: number;
}

export type GameItemKind = 'CHARACTER' | 'SKIN' | 'MAP' | 'VEHICLE' | 'MODE' | 'TEAM';

export interface GameItem {
  id: number;
  kind: GameItemKind;
  name: string;
  subtitle: string | null;
  description: string | null;
  imageUrl: string | null;
}

export type ArticleKind = 'NEWS' | 'GUIDE';

export interface ArticleForm {
  kind: ArticleKind;
  gameId: number | null;
  title: string;
  summary: string;
  body: string;
  sourceName: string;
  sourceUrl: string | null;
}

export interface Article extends ArticleForm {
  id: number;
  publishedAt: string;
}
