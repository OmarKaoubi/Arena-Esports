import { NgTemplateOutlet } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AvatarService } from '../core/avatar.service';

/** Avatar (initiales + couleur stable) et nom d'un vrai joueur. */
@Component({
  selector: 'app-player',
  imports: [RouterLink, NgTemplateOutlet],
  template: `
    <ng-template #body>
      <span class="av" [style.background]="bg()" [style.width.px]="size()" [style.height.px]="size()" [style.font-size.px]="size() * .4">
        @if (!broken()) {
          <img [src]="src()" alt="" loading="lazy" (error)="onError()" />
        } @else { {{ initials() }} }
      </span>
      @if (label()) { <span class="nm">{{ name() }}</span> }
    </ng-template>
    @if (link()) {
      <a class="lk" [routerLink]="['/players', id()]"><ng-container [ngTemplateOutlet]="body" /></a>
    } @else {
      <ng-container [ngTemplateOutlet]="body" />
    }
  `,
  styles: [`
    :host { display: inline-flex; align-items: center; min-width: 0; }
    .lk { display: inline-flex; align-items: center; gap: 10px; min-width: 0; }
    :host:not(:has(.lk)) { gap: 10px; }
    .lk:hover .nm { text-decoration: underline; }
    .av { border-radius: 50%; display: grid; place-items: center; font-weight: 800; color: #fff; font-family: var(--font-display); flex: none;
          box-shadow: inset 0 0 0 2px rgba(255,255,255,.18); letter-spacing: .5px; }
    .av { overflow: hidden; }
    .av img { width: 100%; height: 100%; object-fit: cover; display: block; }
    .nm { font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  `],
})
export class Player {
  readonly id = input.required<string>();
  readonly name = input.required<string>();
  readonly size = input(34);
  readonly label = input(true);
  readonly link = input(false);

  private readonly avatars = inject(AvatarService);
  readonly src = computed(() => this.avatars.url(this.id(), this.name()));
  /** Dernière image qui n'a pas pu charger : on retombe sur les initiales tant que l'adresse n'a pas changé. */
  private readonly failed = signal<string | null>(null);
  readonly broken = computed(() => this.failed() === this.src());
  onError() { this.failed.set(this.src()); }

  readonly initials = computed(() => {
    const parts = this.name().trim().split(/\s+/).filter(Boolean);
    return ((parts[0]?.[0] ?? '?') + (parts.length > 1 ? parts[parts.length - 1][0] : '')).toUpperCase();
  });
  readonly bg = computed(() => {
    let h = 0;
    for (const c of this.id()) h = (h * 31 + c.charCodeAt(0)) % 360;
    return `linear-gradient(135deg, hsl(${h} 80% 55%), hsl(${(h + 50) % 360} 85% 45%))`;
  });
}
