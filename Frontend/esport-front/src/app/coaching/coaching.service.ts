import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../config';
import { Booking, Offer, Slot } from './coaching.models';

/** Tous les appels vers coaching-service, TOUJOURS via la Gateway (le jeton est ajouté par l'intercepteur). */
@Injectable({ providedIn: 'root' })
export class CoachingService {
  private readonly http = inject(HttpClient);
  private readonly base = `${API_URL}/api/coaching`;

  // --- Public ---
  offers()                     { return this.http.get<Offer[]>(`${this.base}/offers`); }
  freeSlots(coachId: string)   { return this.http.get<Slot[]>(`${this.base}/coaches/${coachId}/slots`); }
  schedule(coachId: string)    { return this.http.get<Slot[]>(`${this.base}/coaches/${coachId}/schedule`); }
  coachFeedbacks(coachId: string) { return this.http.get<any>(`${this.base}/coaches/${coachId}/feedbacks`); }

  // --- Joueur ---
  book(offerId: number, slotId: number) { return this.http.post<Booking>(`${this.base}/bookings`, { offerId, slotId }); }
  myBookings()                 { return this.http.get<Booking[]>(`${this.base}/bookings/me`); }
  pay(id: number, paymentMethod: string) { return this.http.post<Booking>(`${this.base}/bookings/${id}/pay`, { paymentMethod }); }
  paymentIntent(id: number)    { return this.http.get<{ clientSecret: string }>(`${this.base}/bookings/${id}/payment-intent`); }
  syncPayment(id: number)      { return this.http.post<Booking>(`${this.base}/bookings/${id}/pay/sync`, {}); }
  cancel(id: number, reason: string)     { return this.http.patch<Booking>(`${this.base}/bookings/${id}/cancel`, { reason }); }
  // ⬇️ NOUVEAU — noter une séance terminée (note 1 à 5 + commentaire)
  feedback(id: number, rating: number, comment: string) {
    return this.http.post<any>(`${this.base}/bookings/${id}/feedback`, { rating, comment });
  }

  // --- Coach ---
  coachBookings()              { return this.http.get<Booking[]>(`${this.base}/bookings/coach`); }
  confirm(id: number)          { return this.http.patch<Booking>(`${this.base}/bookings/${id}/confirm`, {}); }
  complete(id: number)         { return this.http.patch<Booking>(`${this.base}/bookings/${id}/complete`, {}); }
  createOffer(offer: Partial<Offer>)             { return this.http.post<Offer>(`${this.base}/offers`, offer); }
  createSlot(slot: { startAt: string; endAt: string }) { return this.http.post<Slot>(`${this.base}/availabilities`, slot); }
}

/** Extrait un message lisible d'une erreur (format Problem Details de nos services, ou erreur de la Gateway). */
export function errorMessage(err: any): string {
  if (err?.status === 0) return 'Serveur injoignable (Gateway arrêtée ?)';
  return err?.error?.detail ?? err?.error?.error ?? err?.message ?? 'Erreur inconnue';
}
