export type TournamentStatus = 'DRAFT' | 'OPEN' | 'IN_PROGRESS' | 'FINISHED' | 'CANCELLED';
export type MatchStatus = 'SCHEDULED' | 'LIVE' | 'FINISHED' | 'CANCELLED';

export interface Tournament {
  id: number;
  name: string;
  gameId: number;
  startDate: string | null;
  endDate: string | null;
  maxParticipants: number | null;
  status: TournamentStatus;
}

export interface Match {
  id: number;
  tournamentId: number | null;
  gameId: number;
  firstPlayerId: number;
  secondPlayerId: number;
  firstPlayerScore: number | null;
  secondPlayerScore: number | null;
  winnerId: number | null;
  round: number | null;
  scheduledAt: string | null;
  status: MatchStatus;
}

export interface Rating {
  playerId: number;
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
  firstPlayerId: number;
  secondPlayerId: number;
  round: number | null;
  scheduledAt?: string | null;
}
