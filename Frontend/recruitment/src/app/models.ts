export interface Opening {
  id: number;
  organizationId: number;
  /** Compte qui a publié l'offre (null en mode libre). */
  recruiterId: string | null;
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
  playerId: string;
  message: string | null;
  status: ApplicationStatus;
  createdAt: string;
}

export interface ApplicationRequest {
  openingId: number;
  /** Absent en mode sécurisé : le joueur est celui du jeton. */
  playerId?: string;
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
  playerId: string;
  gameId: number;
  matchesPlayed: number;
  wins: number;
  losses: number;
  /** Seulement dans la plateforme (service de classement). */
  elo?: number;
}

export interface Game { id: number; name: string; coverUrl?: string | null; backgroundUrl?: string | null; slug?: string }

// Jeux : catalogue de NexusPlay (auth.ts), sinon cette liste. Organisations : liste fixe.
export const GAMES: Game[] = [
  { id: 1, name: 'League of Legends' },
  { id: 2, name: 'Valorant' },
  { id: 3, name: 'CS2' },
];

export const ORGANIZATIONS = [
  { id: 1, name: 'Carthage Eagles' },
  { id: 2, name: 'Sahel Gaming' },
  { id: 3, name: 'Medina Esports' },
];

export const REGIONS = ['Europe', 'Afrique', 'Amérique du Nord', 'Asie'];

export function gameName(id: number): string {
  return GAMES.find((g) => g.id === id)?.name ?? 'Jeu #' + id;
}

/** Visuel servi par NexusPlay : jaquette ou fond du jeu. */
export function gameArt(id: number, kind: 'coverUrl' | 'backgroundUrl', site: string | undefined): string | null {
  const g = GAMES.find((x) => x.id === id);
  return site && g?.slug ? site + (g[kind] ?? `/games/${g.slug}.svg`) : null;
}

export function organizationName(id: number): string {
  return ORGANIZATIONS.find((o) => o.id === id)?.name ?? 'Org #' + id;
}

/** Extrait un message lisible d'une erreur HTTP du backend. */
export function errorMessage(e: any): string {
  if (e?.status === 0) {
    return 'Backend injoignable. Vérifie que Eureka, la Gateway et recruitment-service tournent.';
  }
  const body = e?.error;
  if (e?.status === 403) {
    return body?.message ?? 'Erreur 403 : accès refusé, votre rôle ne permet pas cette action. Il faut le rôle RECRUITER.';
  }
  if (typeof body === 'string' && body) return body;
  if (body?.message) return body.message;
  if (body?.errors) return JSON.stringify(body.errors);
  if (body?.detail) return body.detail;
  return 'Erreur ' + (e?.status ?? '') + ' : ' + (e?.statusText ?? 'inconnue');
}
