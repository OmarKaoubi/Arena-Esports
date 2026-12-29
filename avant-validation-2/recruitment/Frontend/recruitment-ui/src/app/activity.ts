import { Application, ApplicationStatus, EventEntry, Opening } from './models';

export type Kind = 'offre' | 'candidature' | 'match' | 'coaching' | 'compte';

/** Une ligne du fil d'activité, déjà traduite en français courant. */
export interface Activity {
  at: Date;
  kind: Kind;
  icon: string;
  /** Joueur ou coach concerné : son nom remplace {0}, celui du second {1}. */
  people: string[];
  text: string;
  detail?: string;
  status?: ApplicationStatus;
}

export const STATUS: Record<ApplicationStatus, { label: string; badge: string }> = {
  PENDING: { label: 'En attente', badge: 'badge-orange' },
  ACCEPTED: { label: 'Acceptée', badge: 'badge-green' },
  REJECTED: { label: 'Refusée', badge: 'badge-red' },
  WITHDRAWN: { label: 'Retirée', badge: 'badge-grey' },
};

/** Contenu d'un événement : du JSON, ou l'affichage d'un record Java « Nom[cle=valeur, cle=valeur] ». */
export function eventData(payload: string): Record<string, string> {
  let entries: [string, unknown][];
  try {
    entries = Object.entries(JSON.parse(payload) as Record<string, unknown>);
  } catch {
    entries = [...payload.matchAll(/(\w+)=(.*?)(?=, \w+=|\]$)/g)].map((m) => [m[1], m[2]]);
  }
  return Object.fromEntries(entries.filter(([, v]) => v !== null && v !== 'null').map(([k, v]) => [k, String(v)]));
}

/**
 * Offres et candidatures viennent de la base ; le reste (matchs, coaching, comptes) des événements reçus des autres services.
 * Du plus récent au plus ancien.
 */
export function buildActivity(openings: Opening[], applications: Application[], events: EventEntry[]): Activity[] {
  const title = (id: number | string) => openings.find((o) => o.id === +id)?.title;
  const list: Activity[] = [];

  for (const o of openings) {
    list.push({ at: new Date(o.createdAt), kind: 'offre', icon: '💼', people: [], text: `Nouvelle offre : ${o.title}`, detail: o.requiredRole ? `Poste : ${o.requiredRole}` : undefined });
  }
  for (const a of applications) {
    list.push({
      at: new Date(a.createdAt), kind: 'candidature', icon: '✉️', people: [a.playerId], status: a.status,
      text: `{0} a postulé à « ${title(a.openingId) ?? 'une offre supprimée'} »`, detail: a.message ?? undefined,
    });
  }

  const deleted = new Set(events.filter((e) => e.routingKey === 'player.deleted').map((e) => eventData(e.payload)['playerId']));
  for (const e of events) {
    // Recruitment note deux fois ses propres événements (à l'envoi, puis au retour) : on garde le retour
    if (e.direction === 'PUBLIE') continue;
    const d = eventData(e.payload);
    const at = new Date(e.at);
    // une personne qui a supprimé son compte ne doit plus apparaître
    if (e.routingKey !== 'player.deleted' && [d['playerId'], d['coachId']].some((id) => deleted.has(id))) continue;
    const session = [d['coachId'], d['playerId']];
    switch (e.routingKey) {
      case 'opening.closed':
        if (title(d['openingId'])) list.push({ at, kind: 'offre', icon: '🔒', people: [], text: `Offre fermée : ${title(d['openingId'])}` });
        break;
      case 'offer.accepted':
        list.push({ at, kind: 'candidature', icon: '🎉', people: [d['playerId']], text: `{0} est recruté : ${d['openingTitle'] ?? title(d['openingId']) ?? 'offre supprimée'}` });
        break;
      case 'match.finished': {
        const first = d['winnerId'] === d['firstPlayerId'];
        const score = first ? [d['firstPlayerScore'], d['secondPlayerScore']] : [d['secondPlayerScore'], d['firstPlayerScore']];
        if (d['winnerId'] && d['loserId']) list.push({ at, kind: 'match', icon: '🏆', people: [d['winnerId'], d['loserId']], text: `{0} a battu {1}`, detail: score[0] && score[1] ? `Score : ${score.join(' - ')}` : undefined });
        break;
      }
      case 'coaching.booked':
        list.push({ at, kind: 'coaching', icon: '🎓', people: session, text: '{1} a réservé une séance avec {0}', detail: d['offerTitle'] });
        break;
      case 'coaching.confirmed':
        list.push({ at, kind: 'coaching', icon: '🎓', people: session, text: '{0} a confirmé la séance de {1}' });
        break;
      case 'coaching.completed':
        list.push({ at, kind: 'coaching', icon: '🎓', people: session, text: '{1} a terminé une séance avec {0}' });
        break;
      case 'coaching.cancelled':
        list.push({ at, kind: 'coaching', icon: '🚫', people: session, text: 'Séance annulée entre {0} et {1}', detail: d['reason'] });
        break;
      case 'player.deleted':
        list.push({ at, kind: 'compte', icon: '👤', people: [], text: 'Un joueur a supprimé son compte', detail: 'Ses candidatures en attente sont retirées' });
        break;
    }
  }
  return list.sort((a, b) => b.at.getTime() - a.at.getTime());
}

/** « Aujourd'hui », « Hier » ou la date. */
export function dayLabel(at: Date, now = new Date()): string {
  const day = (d: Date) => new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();
  const days = Math.round((day(now) - day(at)) / 86_400_000);
  if (days === 0) return "Aujourd'hui";
  if (days === 1) return 'Hier';
  return at.toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' });
}
