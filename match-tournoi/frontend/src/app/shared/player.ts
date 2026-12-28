import { Component, computed, input } from '@angular/core';

/** Avatar généré à partir de l'identifiant du joueur (couleur stable). */
@Component({
  selector: 'app-player',
  template: `
    <span class="av" [style.background]="bg()" [style.width.px]="size()" [style.height.px]="size()" [style.font-size.px]="size() * .38">{{ id() % 100 }}</span>
    @if (label()) { <span class="nm"><ng-content>Joueur #{{ id() }}</ng-content></span> }
  `,
  styles: [`
    :host { display: inline-flex; align-items: center; gap: 10px; }
    .av { border-radius: 50%; display: grid; place-items: center; font-weight: 800; color: #fff; font-family: var(--font-display); flex: none; box-shadow: inset 0 0 0 2px rgba(255,255,255,.18); }
    .nm { font-weight: 600; white-space: nowrap; }
  `],
})
export class Player {
  readonly id = input.required<number>();
  readonly size = input(34);
  readonly label = input(true);
  readonly bg = computed(() => {
    const h = (this.id() * 47) % 360;
    return `linear-gradient(135deg, hsl(${h} 80% 55%), hsl(${(h + 50) % 360} 85% 45%))`;
  });
}
