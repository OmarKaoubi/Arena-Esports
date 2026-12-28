import { DatePipe } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';
import { PLATFORM_LABEL, ReplayResponse } from '../models/api.models';
import { DurationPipe } from './format';
import { Icon } from './icon';
import { Thumbnail } from './thumbnail';

@Component({
  selector: 'app-replay-card',
  imports: [DatePipe, DurationPipe, Icon, Thumbnail],
  template: `
    @let r = replay();
    <article class="card">
      <a class="thumb" [href]="r.replayUrl" target="_blank" rel="noopener noreferrer" [attr.aria-label]="'Watch ' + r.title">
        <app-thumbnail [src]="r.thumbnailUrl" [label]="platform()" />
        <span class="corner-br chip">{{ r.durationSeconds | duration }}</span>
      </a>
      <div class="card-body column">
        <h3>{{ r.title }}</h3>
        <p class="muted">{{ platform() }}, added {{ r.createdAt | date: 'd MMM y' }}</p>
        <a class="link url" [href]="r.replayUrl" target="_blank" rel="noopener noreferrer">{{ r.replayUrl }}</a>
        <div class="actions">
          <a class="btn btn-small" [href]="r.replayUrl" target="_blank" rel="noopener noreferrer"><app-icon name="out" />Watch</a>
          @if (editable()) {
            <button type="button" class="btn btn-small" (click)="edit.emit()"><app-icon name="edit" />Edit</button>
            <button type="button" class="btn btn-small btn-danger" (click)="remove.emit()"><app-icon name="trash" />Delete</button>
          }
        </div>
      </div>
    </article>`,
})
export class ReplayCard {
  readonly replay = input.required<ReplayResponse>();
  readonly editable = input(false);
  readonly edit = output<void>();
  readonly remove = output<void>();
  protected readonly platform = computed(() => PLATFORM_LABEL[this.replay().platform]);
}
