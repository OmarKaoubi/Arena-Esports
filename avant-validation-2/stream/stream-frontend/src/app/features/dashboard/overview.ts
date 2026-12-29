import { Component, computed } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DurationPipe } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { EmptyState, LoadError } from '../../shared/ui';
import { myStreams } from './my-streams-data';
import { StreamRow } from './stream-row';

@Component({
  imports: [RouterLink, DurationPipe, Icon, EmptyState, LoadError, StreamRow],
  template: `
    <div class="section-head">
      <h1>Creator dashboard</h1>
      <a class="btn btn-primary" routerLink="/dashboard/streams/new"><app-icon name="plus" />New stream</a>
    </div>
    @if (mine.data.error()) {
      <app-load-error [message]="mine.errorText()" (retry)="mine.data.reload()" />
    } @else if (!mine.data.hasValue()) {
      <div class="skeleton stats-skeleton" aria-label="Loading"></div>
    } @else {
      <dl class="stats">
        <div><dt>Streams</dt><dd>{{ mine.list().length }}</dd></div>
        <div><dt>Viewers now</dt><dd>{{ viewers() }}</dd></div>
        <div><dt>Time streamed</dt><dd>{{ seconds() | duration }}</dd></div>
        <div><dt>Ended streams</dt><dd>{{ ended() }}</dd></div>
      </dl>

      <h2>On air</h2>
      @if (live(); as s) {
        <app-stream-row [stream]="s" (changed)="mine.data.reload()" />
      } @else {
        <app-empty heading="You are offline" text="Start OBS. Native streams go live by themselves; for Twitch and YouTube, press Start on the stream." />
      }

      <h2>Ready to start</h2>
      @for (s of ready(); track s.id) {
        <app-stream-row [stream]="s" (changed)="mine.data.reload()" />
      } @empty {
        <app-empty heading="Nothing prepared" text="Set up your next broadcast now.">
          <a class="btn" routerLink="/dashboard/streams/new">New stream</a>
        </app-empty>
      }

      @if (history().length) {
        <div class="section-head"><h2>Recent history</h2><a class="link" routerLink="/dashboard/streams" [queryParams]="{ tab: 'ENDED' }">See all</a></div>
        @for (s of history(); track s.id) { <app-stream-row [stream]="s" (changed)="mine.data.reload()" /> }
      }
    }`,
})
export class Overview {
  protected readonly mine = myStreams();
  protected readonly live = computed(() => this.mine.list().find((s) => s.status === 'LIVE'));
  protected readonly ready = computed(() => this.mine.list().filter((s) => s.status === 'CREATED').slice(0, 3));
  protected readonly history = computed(() => this.mine.list().filter((s) => s.status === 'ENDED').slice(0, 3));
  protected readonly ended = computed(() => this.mine.list().filter((s) => s.status === 'ENDED').length);
  protected readonly viewers = computed(() => this.mine.list().reduce((n, s) => n + s.viewerCount, 0));
  protected readonly seconds = computed(() => this.mine.list().reduce((n, s) => n + (s.durationSeconds ?? 0), 0));
}
