import { Component, input, linkedSignal } from '@angular/core';

/** A remote preview image with a drawn fallback when the platform has none. */
@Component({
  selector: 'app-thumbnail',
  template: `
    @if (src() && !failed()) {
      <img [src]="src()" alt="" loading="lazy" referrerpolicy="no-referrer" (error)="failed.set(true)" />
    } @else {
      <span class="thumb-fallback">{{ label() }}</span>
    }`,
})
export class Thumbnail {
  readonly src = input<string | null>(null);
  readonly label = input('');
  protected readonly failed = linkedSignal({ source: this.src, computation: () => false });
}
