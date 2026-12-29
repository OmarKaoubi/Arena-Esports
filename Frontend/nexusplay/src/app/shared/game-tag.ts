import { Component, computed, inject, input } from '@angular/core';
import { GamesService } from '../core/games.service';
import { Art } from './art';

/** Vignette et nom d'un jeu, à partir de son identifiant. */
@Component({
  selector: 'app-game',
  imports: [Art],
  template: `@if (game(); as g) { <img [appArt]="g.coverUrl" [slug]="g.slug" alt=""><span>{{ g.name }}</span> }`,
  styles: [`
    :host { display: inline-flex; align-items: center; gap: 8px; min-width: 0; font-size: 13px; font-weight: 600; color: #c3c7e2; }
    img { width: 22px; height: 28px; border-radius: 5px; object-fit: cover; flex: none; }
    span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  `],
})
export class GameTag {
  readonly id = input.required<number>();
  private readonly games = inject(GamesService);
  readonly game = computed(() => this.games.get(this.id()));
}
