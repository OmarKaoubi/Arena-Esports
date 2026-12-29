import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { GamesService } from '../core/games.service';
import { Article } from '../core/models';
import { Art } from './art';

@Component({
  selector: 'app-article-card',
  imports: [RouterLink, DatePipe, Art],
  template: `
    <a class="card hover" [routerLink]="['/news', a().id]" [style.--accent]="game()?.accent">
      <img [appArt]="game()?.backgroundUrl" [slug]="game()?.slug" [class.center]="!game()" alt="">
      <div>
        <span class="k">{{ a().kind === 'NEWS' ? 'Actualité' : 'Guide' }} · {{ game()?.name ?? 'Esport' }}</span>
        <h3>{{ a().title }}</h3>
        <p>{{ a().summary }}</p>
        <small class="muted">{{ a().publishedAt | date: 'd MMMM y' }} · {{ a().sourceName }}</small>
      </div>
    </a>
  `,
  styles: [`
    :host { display: block; } .card { --accent: var(--violet); padding: 0; overflow: hidden; height: 100%; display: flex; flex-direction: column; } .card:hover { border-color: var(--accent); }
    img { width: 100%; height: 150px; object-fit: cover; object-position: 50% 25%; } img.center { object-position: 50% 52%; }
    div { padding: 16px 18px 18px; display: flex; flex-direction: column; gap: 6px; flex: 1; }
    .k { font-size: 12px; font-weight: 700; color: color-mix(in srgb, var(--accent) 65%, white); } h3 { font-size: 20px; line-height: 1.2; }
    p { margin: 0; color: #b6bbd9; } small { margin-top: auto; padding-top: 6px; }
  `],
})
export class ArticleCard {
  readonly a = input.required<Article>();
  private readonly games = inject(GamesService);
  readonly game = computed(() => this.games.get(this.a().gameId));
}
