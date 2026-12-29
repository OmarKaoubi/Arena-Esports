/** Les objets renvoyés par coaching-service (mêmes champs que les DTO Java). */
export interface Offer {
  id: number; coachId: string;
  coachName?: string | null;          // ⬇️ NOUVEAU : nom du coach ("coach1")
  gameId: number; title: string; description: string;
  level: string; price: number; durationMinutes: number; active: boolean;
}

export interface Slot {
  id: number; coachId: string; startAt: string; endAt: string; booked: boolean;
}

export interface Booking {
  id: number; offerId: number; offerTitle: string; slotId: number;
  coachId: string;
  coachName?: string | null;          // ⬇️ NOUVEAU : nom du coach de la réservation
  playerId: string; startAt: string; endAt: string; price: number;
  status: 'PENDING' | 'CONFIRMED' | 'COMPLETED' | 'CANCELLED';
  paymentStatus: 'UNPAID' | 'PAID' | 'FAILED' | 'REFUNDED';
  paymentId?: string; cancelReason?: string | null; cancelledBy?: string | null;
  /** true : paiement simulé (aucune clé Stripe configurée), aucun argent. */
  simulatedPayment: boolean;
}
