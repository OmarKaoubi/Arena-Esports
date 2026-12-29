import { Injectable, computed, inject, signal } from '@angular/core';
import { ApiService } from './api.service';
import { Game } from './models';

/** Catalogue des jeux, chargé une fois : tournois et classements ne connaissent que l'identifiant du jeu. */
@Injectable({ providedIn: 'root' })
export class GamesService {
  private readonly api = inject(ApiService);
  readonly all = signal<Game[]>([]);
  /** Jeux sur lesquels on peut créer un tournoi. */
  readonly active = computed(() => this.all().filter(g => g.active));

  constructor() { this.reload(); }

  reload() { this.api.games().subscribe({ next: g => this.all.set(g), error: () => undefined }); }
  get(id: number | null | undefined) { return this.all().find(g => g.id === id); }
  name(id: number) { return this.get(id)?.name ?? 'Jeu'; }
}
