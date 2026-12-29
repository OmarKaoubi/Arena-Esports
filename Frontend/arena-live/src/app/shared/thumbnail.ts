import { Component, computed, inject, input, linkedSignal } from '@angular/core';
import { GameArt } from './game-art';

/** A remote preview image; without one, the game's artwork, then a drawn fallback. */
@Component({
  selector: 'app-thumbnail',
  template: `
    @if (image(); as url) {
      <img [src]="url" alt="" loading="lazy" referrerpolicy="no-referrer" (error)="failed.set(failed() + 1)" />
    } @else {
      <span class="thumb-fallback">{{ label() }}</span>
    }`,
})
export class Thumbnail {
  readonly src = input<string | null>(null);
  readonly label = input('');
  private readonly art = inject(GameArt);
  protected readonly choices = computed(() => [this.src(), this.art.of(this.label())].filter((u): u is string => !!u));
  protected readonly failed = linkedSignal({ source: this.choices, computation: () => 0 });
  protected readonly image = computed(() => this.choices()[this.failed()] ?? null);
}
