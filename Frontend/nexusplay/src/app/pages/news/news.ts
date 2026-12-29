import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { GamesService } from '../../core/games.service';
import { Article, ArticleForm, ArticleKind } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { ArticleCard } from '../../shared/article-card';
import { Modal } from '../../shared/modal';
import { Pagination } from '../../shared/pagination';

@Component({
  selector: 'app-news',
  imports: [FormsModule, ArticleCard, Modal, Pagination],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h1>Actualités et guides</h1><p>Les résultats de la scène esport, avec leur source, et des conseils pour progresser.</p></div>
        @if (auth.isAdmin()) { <button class="btn" (click)="openForm()">Publier un article</button> }
      </div>
      <div class="row spread" style="margin-bottom:22px">
        <div class="chips">@for (k of kinds; track k.value) { <button class="chip" [class.on]="kind() === k.value" (click)="kind.set(k.value); reload()">{{ k.label }}</button> }</div>
        <select class="pick" aria-label="Filtrer par jeu" [ngModel]="gameId()" (ngModelChange)="gameId.set($event); reload()">
          <option [ngValue]="null">Tous les jeux</option>
          @for (g of games.all(); track g.id) { <option [ngValue]="g.id">{{ g.name }}</option> }
        </select>
      </div>
      <div class="grid cols-3">
        @for (a of items(); track a.id) { <app-article-card [a]="a" /> }
        @empty { <div class="empty" style="grid-column:1/-1">{{ loading() ? 'Chargement…' : 'Aucun article pour ce choix.' }}</div> }
      </div>
      <app-pagination [page]="page()" [totalPages]="totalPages()" [total]="total()" (go)="page.set($event); load()" />
    </div>
    @if (form(); as f) {
      <app-modal title="Publier un article" (closed)="form.set(null)">
        <form class="form-grid" (ngSubmit)="publish(f)" #n="ngForm">
          <label class="f">Type<select name="kind" [(ngModel)]="f.kind"><option value="NEWS">Actualité</option><option value="GUIDE">Guide</option></select></label>
          <label class="f">Jeu<select name="game" [(ngModel)]="f.gameId"><option [ngValue]="null">Général</option>@for (g of games.all(); track g.id) { <option [ngValue]="g.id">{{ g.name }}</option> }</select></label>
          <label class="f full">Titre<input name="title" [(ngModel)]="f.title" required maxlength="160"></label>
          <label class="f full">Résumé<input name="summary" [(ngModel)]="f.summary" required maxlength="300"></label>
          <label class="f full">Texte<textarea name="body" rows="8" [(ngModel)]="f.body" required maxlength="6000" placeholder="Une ligne vide sépare deux paragraphes. « ## » commence un intertitre."></textarea></label>
          <label class="f">Source<input name="source" [(ngModel)]="f.sourceName" required maxlength="80"></label>
          <label class="f">Lien de la source<input name="url" [(ngModel)]="f.sourceUrl" [required]="f.kind === 'NEWS'" pattern="https://.+" placeholder="https://"></label>
          <div class="full row" style="justify-content:flex-end"><button type="button" class="btn ghost" (click)="form.set(null)">Annuler</button><button class="btn" [disabled]="n.invalid">Publier</button></div>
        </form>
      </app-modal>
    }
  `,
  styles: [`.pick { max-width: 240px; }`],
})
export class News {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);
  readonly games = inject(GamesService);
  readonly kinds: { value: ArticleKind | ''; label: string }[] = [{ value: '', label: 'Tout' }, { value: 'NEWS', label: 'Actualités' }, { value: 'GUIDE', label: 'Guides' }];
  readonly kind = signal<ArticleKind | ''>('');
  readonly gameId = signal<number | null>(null);
  readonly items = signal<Article[]>([]);
  readonly loading = signal(true);
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly total = signal(0);
  readonly form = signal<ArticleForm | null>(null);

  constructor() { this.load(); }
  reload() { this.page.set(0); this.load(); }
  load() {
    this.loading.set(true);
    this.api.articles({ kind: this.kind(), gameId: this.gameId(), page: this.page(), size: 9 }).subscribe({
      next: p => { this.items.set(p.content); this.totalPages.set(p.totalPages); this.total.set(p.totalElements); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }
  openForm() { this.form.set({ kind: 'GUIDE', gameId: null, title: '', summary: '', body: '', sourceName: 'NexusPlay', sourceUrl: null }); }
  publish(f: ArticleForm) {
    this.api.createArticle({ ...f, sourceUrl: f.sourceUrl || null }).subscribe(a => { this.toast.ok('Article publié'); this.router.navigate(['/news', a.id]); });
  }
}
