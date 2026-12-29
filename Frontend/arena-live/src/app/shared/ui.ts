import { Component, computed, inject, input, output } from '@angular/core';
import { StreamStatus } from '../models/api.models';
import { ToastService } from '../core/toast.service';
import { Icon } from './icon';

@Component({
  selector: 'app-status',
  template: `<span class="tag" [class]="'tag tag-' + status().toLowerCase()">{{ label() }}</span>`,
})
export class StatusTag {
  readonly status = input.required<StreamStatus>();
  protected readonly label = computed(() => ({ LIVE: 'LIVE', CREATED: 'Not started', ENDED: 'Ended' })[this.status()]);
}

@Component({
  selector: 'app-viewers',
  imports: [Icon],
  template: `<span class="viewers" [attr.aria-label]="count() + ' viewers'"><app-icon name="eye" />{{ count() }}</span>`,
})
export class ViewerCounter {
  readonly count = input.required<number>();
}

@Component({
  selector: 'app-skeletons',
  template: `
    <div class="card-grid" aria-busy="true" aria-label="Loading">
      @for (i of items(); track i) {
        <div><div class="skeleton thumb"></div><div class="skeleton line"></div><div class="skeleton line short"></div></div>
      }
    </div>`,
})
export class Skeletons {
  readonly count = input(6);
  protected readonly items = computed(() => Array.from({ length: this.count() }, (_, i) => i));
}

@Component({
  selector: 'app-empty',
  template: `<div class="empty"><h3>{{ heading() }}</h3><p>{{ text() }}</p><ng-content /></div>`,
})
export class EmptyState {
  readonly heading = input.required<string>();
  readonly text = input('');
}

@Component({
  selector: 'app-load-error',
  template: `<div class="empty" role="alert"><h3>Could not load this</h3><p>{{ message() }}</p>
    <button type="button" class="btn" (click)="retry.emit()">Try again</button></div>`,
})
export class LoadError {
  readonly message = input.required<string>();
  readonly retry = output<void>();
}

@Component({
  selector: 'app-toasts',
  imports: [Icon],
  template: `
    <div class="toasts" aria-live="polite">
      @for (toast of toasts.toasts(); track toast.id) {
        <div class="toast" [class.toast-error]="toast.kind === 'error'">
          <span>{{ toast.text }}</span>
          <button type="button" class="icon-btn" aria-label="Dismiss" (click)="toasts.dismiss(toast.id)"><app-icon name="x" /></button>
        </div>
      }
    </div>`,
})
export class ToastHost {
  protected readonly toasts = inject(ToastService);
}
