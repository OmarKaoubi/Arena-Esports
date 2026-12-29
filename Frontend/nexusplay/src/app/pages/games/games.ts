import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { GamesService } from '../../core/games.service';
import { Art } from '../../shared/art';

@Component({
  selector: 'app-games',
  imports: [FormsModule, RouterLink, Art],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h1>Jeux</h1><p>Choisis ton jeu pour voir ses tournois, son classement et ses guides.</p></div>
        <input class="search" type="search" placeholder="Rechercher un jeu" aria-label="Rechercher un jeu" [ngModel]="q()" (ngModelChange)="q.set($event)">
      </div>
      <div class="chips" style="margin-bottom:22px">
        <button class="chip" [class.on]="!category()" (click)="category.set('')">Tous</button>
        @for (c of categories(); track c) { <button class="chip" [class.on]="category() === c" (click)="category.set(c)">{{ c }}</button> }
      </div>
      <div class="cover-grid big">
        @for (g of shown(); track g.id) {
          <a class="cover" [class.off]="!g.active" [routerLink]="['/games', g.slug]" [style.--accent]="g.accent">
            <img [appArt]="g.coverUrl" [slug]="g.slug" [alt]="'Jaquette de ' + g.name">
            <div><b>{{ g.name }}</b><small>{{ g.active ? (g.tournaments ? g.tournaments + (g.tournaments > 1 ? ' tournois' : ' tournoi') : 'Aucun tournoi pour l’instant') : 'Retiré du catalogue' }}</small></div>
          </a>
        } @empty { <div class="empty" style="grid-column:1/-1">{{ games.all().length ? 'Aucun jeu ne correspond à ta recherche.' : 'Chargement du catalogue…' }}</div> }
      </div>
    </div>
  `,
  styles: [`.search { max-width: 280px; } .big { grid-template-columns: repeat(auto-fill, minmax(min(210px, 44%), 1fr)); }`],
})
export class Games {
  readonly games = inject(GamesService);
  readonly q = signal('');
  readonly category = signal('');
  readonly categories = computed(() => [...new Set(this.games.all().flatMap(g => g.categories))].sort((a, b) => a.localeCompare(b)));
  readonly shown = computed(() => {
    const q = this.q().trim().toLowerCase(), c = this.category();
    return this.games.all().filter(g => (!q || g.name.toLowerCase().includes(q)) && (!c || g.categories.includes(c)));
  });
}
