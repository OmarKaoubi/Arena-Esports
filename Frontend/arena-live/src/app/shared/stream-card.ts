import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PLATFORM_LABEL, StreamSummary } from '../models/api.models';
import { DurationPipe } from './format';
import { Thumbnail } from './thumbnail';
import { StatusTag, ViewerCounter } from './ui';

@Component({
  selector: 'app-stream-card',
  imports: [RouterLink, Thumbnail, StatusTag, ViewerCounter, DurationPipe],
  template: `
    @let s = stream();
    <a class="card stream-card" [routerLink]="['/streams', s.id]">
      <div class="thumb">
        <app-thumbnail [src]="s.thumbnailUrl" [label]="s.gameName" />
        <app-status class="corner-tl" [status]="s.status" />
        @if (s.status === 'LIVE') { <app-viewers class="corner-br" [count]="s.viewerCount" /> }
        @if (s.status === 'ENDED') { <span class="corner-br chip">{{ s.durationSeconds | duration }}</span> }
      </div>
      <div class="card-body">
        <span class="avatar" aria-hidden="true">{{ initial() }}</span>
        <div class="meta">
          <h3>{{ s.title }}</h3>
          <p>{{ s.streamerName }}</p>
          <p class="muted">{{ s.gameName }} on {{ platform() }}</p>
        </div>
      </div>
    </a>`,
})
export class StreamCard {
  readonly stream = input.required<StreamSummary>();
  protected readonly initial = computed(() => this.stream().streamerName.charAt(0).toUpperCase());
  protected readonly platform = computed(() => PLATFORM_LABEL[this.stream().platform]);
}
