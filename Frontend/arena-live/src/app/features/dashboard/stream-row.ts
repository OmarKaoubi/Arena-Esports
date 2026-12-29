import { DatePipe } from '@angular/common';
import { Component, inject, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { StreamResponse } from '../../models/api.models';
import { DurationPipe } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { Thumbnail } from '../../shared/thumbnail';
import { StatusTag, ViewerCounter } from '../../shared/ui';
import { StreamActions } from './stream-actions';

@Component({
  selector: 'app-stream-row',
  imports: [DatePipe, DurationPipe, RouterLink, Icon, Thumbnail, StatusTag, ViewerCounter],
  template: `
    @let s = stream();
    <article class="stream-row">
      <div class="thumb"><app-thumbnail [src]="s.thumbnailUrl" [label]="s.gameName" /></div>
      <div class="meta">
        <h3><a [routerLink]="['/streams', s.id]">{{ s.title }}</a></h3>
        <p class="muted">{{ s.gameName }}@if (s.startedAt) {, {{ s.startedAt | date: 'd MMM, HH:mm' }}}@if (s.status === 'ENDED') {, lasted {{ s.durationSeconds | duration }}}</p>
        <p class="row-status"><app-status [status]="s.status" />
          @if (s.status === 'LIVE') { <app-viewers [count]="s.viewerCount" /> <span class="muted">for {{ s.durationSeconds | duration }}</span> }
        </p>
      </div>
      <div class="actions">
        @if (s.playback && s.status !== 'ENDED') {
          <a class="btn btn-small" [class.btn-primary]="s.status === 'CREATED'" [routerLink]="['/dashboard/streams', s.id, 'broadcast']"><app-icon name="video" />OBS setup</a>
        }
        @if (s.status === 'CREATED' && !s.playback) {
          <button type="button" class="btn btn-primary btn-small" [disabled]="actions.busy() === s.id" (click)="actions.start(s, emit)"><app-icon name="play" />Start</button>
        }
        @if (s.status === 'LIVE') {
          <button type="button" class="btn btn-danger btn-small" [disabled]="actions.busy() === s.id" (click)="actions.stop(s, emit)"><app-icon name="stop" />End stream</button>
        }
        @if (s.status === 'ENDED') {
          <a class="btn btn-small" [routerLink]="['/streams', s.id, 'replays']"><app-icon name="film" />Replays</a>
        }
        <a class="btn btn-small" [routerLink]="['/dashboard/streams', s.id, 'edit']"><app-icon name="edit" />Edit</a>
        <a class="btn btn-small" [routerLink]="['/streams', s.id]">View</a>
      </div>
    </article>`,
})
export class StreamRow {
  protected readonly actions = inject(StreamActions);
  readonly stream = input.required<StreamResponse>();
  readonly changed = output<void>();
  protected readonly emit = () => this.changed.emit();
}
