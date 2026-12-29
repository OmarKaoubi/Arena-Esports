import { Directive, computed, input, linkedSignal } from '@angular/core';

/** Visuel d'un jeu. S'il manque : le dessin du jeu fait pour NexusPlay, puis un dessin neutre. Jamais d'image cassée. */
@Directive({
  selector: 'img[appArt]',
  host: { '[src]': 'src()', '(error)': 'next()', loading: 'lazy', decoding: 'async' },
})
export class Art {
  readonly appArt = input.required<string | null | undefined>();
  readonly slug = input<string | null | undefined>(null);
  private readonly choices = computed(() =>
    [this.appArt(), this.slug() ? `/games/${this.slug()}.svg` : null, '/games/default.svg'].filter((u): u is string => !!u));
  private readonly step = linkedSignal(() => { this.choices(); return 0; });
  readonly src = computed(() => this.choices()[this.step()]);
  next() { if (this.step() < this.choices().length - 1) this.step.update(s => s + 1); }
}
