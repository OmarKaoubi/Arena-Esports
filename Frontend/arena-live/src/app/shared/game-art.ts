import { Injectable, signal } from '@angular/core';
import { environment } from '../../environments/environment';
import { toGameCode } from './format';

interface CatalogueGame { slug: string; name: string; backgroundUrl: string | null }

/** Artwork of the esport platform's game catalogue, used when a stream has no preview. Empty when Arena Live runs alone. */
@Injectable({ providedIn: 'root' })
export class GameArt {
  readonly names = signal<string[]>([]);
  private readonly art = signal<Record<string, string>>({});

  constructor() {
    const site = environment.sites.tournaments;
    if (!site) return;
    fetch(`${environment.apiUrl}/games`)
      .then((r) => (r.ok ? (r.json() as Promise<CatalogueGame[]>) : []))
      .then((games) => {
        this.names.set(games.map((g) => g.name));
        this.art.set(Object.fromEntries(games.map((g) => [toGameCode(g.name), site + (g.backgroundUrl ?? `/games/${g.slug}.svg`)])));
      })
      .catch(() => undefined);   // the site works without artwork
  }

  of(gameName: string): string | null { return this.art()[toGameCode(gameName) ?? ''] ?? null; }
}
