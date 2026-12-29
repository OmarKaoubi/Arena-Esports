import { Component, computed, input, output } from '@angular/core';

@Component({
  selector: 'app-pagination',
  template: `
    @if (totalPages() > 1) {
      <div class="pg">
        <button class="chip" [disabled]="page() === 0" (click)="go.emit(page() - 1)">‹</button>
        @for (p of pages(); track p) {
          <button class="chip" [class.on]="p === page()" (click)="go.emit(p)">{{ p + 1 }}</button>
        }
        <button class="chip" [disabled]="page() >= totalPages() - 1" (click)="go.emit(page() + 1)">›</button>
        <span class="muted small">{{ total() }} résultats</span>
      </div>
    }
  `,
  styles: [`.pg { display: flex; gap: 6px; align-items: center; justify-content: center; margin-top: 22px; flex-wrap: wrap; }
            .chip:disabled { opacity: .35; cursor: not-allowed; } .pg span { margin-left: 10px; }`],
})
export class Pagination {
  readonly page = input.required<number>();
  readonly totalPages = input.required<number>();
  readonly total = input<number>(0);
  readonly go = output<number>();
  readonly pages = computed(() => {
    const t = this.totalPages(), c = this.page();
    const start = Math.max(0, Math.min(c - 2, t - 5));
    return Array.from({ length: Math.min(5, t) }, (_, i) => start + i);
  });
}
