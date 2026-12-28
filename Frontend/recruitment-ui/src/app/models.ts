export interface Opening {
  id: number;
  organizationId: number;
  gameId: number;
  tournamentId: number | null;
  title: string;
  description: string | null;
  requiredRole: string | null;
  minElo: number | null;
  region: string | null;
  deadline: string | null;
  status: 'OPEN' | 'CLOSED';
  createdAt: string;
}

export interface OpeningRequest {
  organizationId: number;
  gameId: number;
  tournamentId: number | null;
  title: string;
  description: string | null;
  requiredRole: string | null;
  minElo: number | null;
  region: string | null;
  deadline: string | null;
}

export type ApplicationStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'WITHDRAWN';

export interface Application {
  id: number;
  openingId: number;
  playerId: number;
  message: string | null;
  status: ApplicationStatus;
  createdAt: string;
}

export interface ApplicationRequest {
  openingId: number;
  playerId: number;
  message: string | null;
}

/** Événement RabbitMQ publié ou reçu par Recruitment (GET /api/events). */
export interface EventEntry {
  at: string;
  direction: string;
  routingKey: string;
  payload: string;
}

/** Réponse d'un microservice partenaire (GET /api/openings/{id}/ecosystem). */
export interface PartnerResult {
  service: string;
  available: boolean;
  data: unknown;
  reason?: string;
}

export interface PlayerStats {
  playerId: number;
  gameId: number;
  matchesPlayed: number;
  wins: number;
  losses: number;
  updatedAt: string;
}

// Listes fixes en attendant les autres microservices (jeux, organisations)
export const GAMES = [
  { id: 1, name: 'League of Legends' },
  { id: 2, name: 'Valorant' },
  { id: 3, name: 'CS2' },
];

export const ORGANIZATIONS = [
  { id: 1, name: 'Team Alpha' },
  { id: 2, name: 'Gaming Corp' },
  { id: 3, name: 'ProTeam' },
];

export const REGIONS = ['Europe', 'Afrique', 'Amérique du Nord', 'Asie'];

export function gameName(id: number): string {
  return GAMES.find((g) => g.id === id)?.name ?? 'Jeu #' + id;
}

export function organizationName(id: number): string {
  return ORGANIZATIONS.find((o) => o.id === id)?.name ?? 'Org #' + id;
}

/** Extrait un message lisible d'une erreur HTTP du backend. */
export function errorMessage(e: any): string {
  if (e?.status === 0) {
    return 'Backend injoignable (Gateway 8095). Vérifie que Eureka, la Gateway et recruitment-service tournent.';
  }
  if (e?.status === 403) {
    return 'Erreur 403 : accès refusé, votre rôle (PLAYER) ne permet pas cette action. Il faut le rôle RECRUITER.';
  }
  const body = e?.error;
  if (typeof body === 'string' && body) return body;
  if (body?.message) return body.message;
  if (body?.errors) return JSON.stringify(body.errors);
  if (body?.detail) return body.detail;
  return 'Erreur ' + (e?.status ?? '') + ' : ' + (e?.statusText ?? 'inconnue');
}
