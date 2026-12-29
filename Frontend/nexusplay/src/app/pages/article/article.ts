import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { GamesService } from '../../core/games.service';
import { Article } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { Art } from '../../shared/art';

/** « ## Titre » suivi de texte, paragraphes séparés par une ligne vide. Toujours affiché comme du texte, jamais comme du HTML. */
export function blocks(body: string) {
  return body.split(/\n{2,}/).flatMap(part => {
    const [first, ...rest] = part.split('\n');
    return first.startsWith('## ') ? [{ title: true, text: first.slice(3) }, ...(rest.length ? [{ title: false, text: rest.join('\n') }] : [])] : [{ title: false, text: part }];
  });
}

@Component({
  selector: 'app-article',
  imports: [DatePipe, RouterLink, Art],
  template: `
    @if (article(); as a) {
      <article [style.--accent]="game()?.accent">
        <img class="bg" [appArt]="game()?.backgroundUrl" [slug]="game()?.slug" alt="">
        <div class="tx">
          <a class="muted small" routerLink="/news">← Actualités et guides</a>
          <h1>{{ a.title }}</h1>
          <p class="lead">{{ a.summary }}</p>
          <p class="muted small">{{ a.publishedAt | date: 'd MMMM y' }} @if (game(); as g) { · <a class="g" [routerLink]="['/games', g.slug]">{{ g.name }}</a> }</p>
          @for (b of parts(); track $index) { @if (b.title) { <h2>{{ b.text }}</h2> } @else { <p>{{ b.text }}</p> } }
          <p class="src">@if (a.sourceUrl) { Source : <a [href]="a.sourceUrl" target="_blank" rel="noopener noreferrer">{{ a.sourceName }} ↗</a> } @else { Guide écrit par {{ a.sourceName }}. }</p>
          @if (auth.isAdmin()) { <button class="btn ghost sm" (click)="remove(a)">Supprimer l'article</button> }
        </div>
      </article>
    } @else if (missing()) { <div class="page"><div class="empty">Cet article n'existe plus. <a routerLink="/news">Voir les autres</a></div></div> }
    @else { <div class="skeleton" style="height:300px;border-radius:0"></div> }
  `,
  styles: [`
    article { --accent: var(--violet); } .bg { width: 100%; height: 320px; object-fit: cover; object-position: 50% 25%; display: block; mask-image: linear-gradient(#000 40%, transparent); }
    .tx { position: relative; max-width: 760px; margin: -110px auto 60px; padding: 0 20px; font-size: 17px; line-height: 1.7; } h1 { font-size: 44px; line-height: 1.08; margin: 10px 0; } h2 { font-size: 24px; margin: 30px 0 4px; }
    p { white-space: pre-line; color: #cfd3ec; } h2 + p { margin-top: 0; } .lead { font-size: 20px; color: var(--text); } .g, .src a { color: color-mix(in srgb, var(--accent) 65%, white); font-weight: 600; } .src { border-top: 1px solid var(--line); padding-top: 16px; margin-top: 34px; font-size: 14px; }
    @media (max-width: 600px) { h1 { font-size: 32px; } .bg { height: 220px; } .tx { margin-top: -60px; } }
  `],
})
export class ArticlePage {
  readonly id = input.required<string>();
  private readonly api = inject(ApiService);
  private readonly games = inject(GamesService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);
  readonly article = signal<Article | null>(null);
  readonly missing = signal(false);
  readonly game = computed(() => this.games.get(this.article()?.gameId));
  readonly parts = computed(() => blocks(this.article()?.body ?? ''));

  constructor() {
    effect(() => {
      const id = this.id();
      this.article.set(null); this.missing.set(false);
      this.api.article(+id).subscribe({ next: a => this.article.set(a), error: () => this.missing.set(true) });
    });
  }
  remove(a: Article) {
    if (!confirm(`Supprimer « ${a.title} » ?`)) return;
    this.api.deleteArticle(a.id).subscribe(() => { this.toast.ok('Article supprimé'); this.router.navigate(['/news']); });
  }
}
