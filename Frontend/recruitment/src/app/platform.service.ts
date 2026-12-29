import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, map, of } from 'rxjs';
import { config, keycloak, username } from './auth';

export interface Tournament { id: number; name: string; gameId: number; status: string }

/** Lien avec Match & Tournoi : noms des joueurs et liste des tournois. Sans lui (projet seul), rien n'est appelé. */
@Injectable({ providedIn: 'root' })
export class PlatformService {
  private readonly http = inject(HttpClient);
  readonly sites = config.sites;

  /** Nom choisi dans Match & Tournoi, sinon celui du compte. */
  readonly myName = signal(username());
  private readonly names = signal<Record<string, string>>({});
  private readonly asked = new Set<string>();

  constructor() {
    // crée aussi le profil joueur à la première visite : le recruteur et le joueur ont un nom dès leur première action
    if (this.sites && keycloak.authenticated) {
      this.http.get<{ displayName: string }>(`${config.apiUrl}/me`)
        .subscribe({ next: (me) => this.myName.set(me.displayName), error: () => undefined });
    }
  }

  /** Charge les noms manquants ; name() les affiche dès qu'ils arrivent. */
  load(ids: (string | null)[]): void {
    if (!this.sites) return;
    for (const id of new Set(ids)) {
      if (!id || this.asked.has(id)) continue;
      this.asked.add(id);
      this.http.get<{ displayName: string }>(`${config.apiUrl}/players/${encodeURIComponent(id)}`)
        .subscribe({ next: (p) => this.names.update((n) => ({ ...n, [id]: p.displayName })), error: (e) => { if (e.status !== 404) this.asked.delete(id); } });   // 404 : compte supprimé, inutile de redemander
    }
  }

  name(id: string): string {
    return this.names()[id] ?? (this.sites ? 'Joueur' : 'Joueur #' + id);
  }

  profile(id: string): string | null {
    return this.sites ? `${this.sites.tournaments}/players/${encodeURIComponent(id)}` : null;
  }

  /** Tournois ouverts ou en cours, proposés dans le formulaire d'offre. */
  tournaments(): Observable<Tournament[]> {
    if (!this.sites) return of([]);
    return this.http.get<{ content: Tournament[] }>(`${config.apiUrl}/tournaments?size=100`)
      .pipe(map((page) => page.content.filter((t) => t.status === 'OPEN' || t.status === 'IN_PROGRESS')));
  }
}
