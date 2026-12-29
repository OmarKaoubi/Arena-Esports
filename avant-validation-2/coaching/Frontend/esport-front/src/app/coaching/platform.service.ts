import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { auth } from '../auth/keycloak';
import { API_URL, PLATFORM } from '../config';

/** Lien avec Match & Tournoi : noms et profils des joueurs. Facultatif : sans lui, le coaching fonctionne à l'identique. */
@Injectable({ providedIn: 'root' })
export class PlatformService {
  private readonly http = inject(HttpClient);
  readonly sites = PLATFORM;

  /** Nom choisi dans le profil du joueur connecté (vide : on garde le nom du compte). */
  readonly myName = signal('');
  private readonly names = signal<Record<string, string>>({});
  private readonly asked = new Set<string>();

  constructor() {
    // crée aussi le profil joueur à la première visite : le coach a un nom et une page dès sa première offre
    if (PLATFORM && auth.isLoggedIn()) {
      this.http.get<{ displayName: string }>(`${API_URL}/api/me`)
        .subscribe({ next: (me) => this.myName.set(me.displayName), error: () => undefined });
    }
  }

  /** Charge les noms manquants ; name() les affiche dès qu'ils arrivent. */
  load(ids: string[]) {
    if (!PLATFORM) return;
    for (const id of new Set(ids)) {
      if (this.asked.has(id)) continue;
      this.asked.add(id);
      this.http.get<{ displayName: string }>(`${API_URL}/api/players/${encodeURIComponent(id)}`)
        .subscribe({ next: (p) => this.names.update((n) => ({ ...n, [id]: p.displayName })), error: () => this.asked.delete(id) });
    }
  }

  name(id: string): string { return this.names()[id] ?? ''; }
  profile(id: string): string { return `${PLATFORM?.tournaments}/players/${encodeURIComponent(id)}`; }
}
