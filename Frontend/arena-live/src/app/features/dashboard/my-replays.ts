import { Component, computed } from '@angular/core';
import { RouterLink } from '@angular/router';
import { EmptyState, LoadError, Skeletons } from '../../shared/ui';
import { myStreams } from './my-streams-data';
import { StreamRow } from './stream-row';

@Component({
  imports: [RouterLink, EmptyState, LoadError, Skeletons, StreamRow],
  template: `
    <h1>My replays</h1>
    <p class="muted">Choose an ended stream to add, edit or delete its replay links.</p>
    @if (mine.data.error()) {
      <app-load-error [message]="mine.errorText()" (retry)="mine.data.reload()" />
    } @else if (!mine.data.hasValue()) {
      <app-skeletons [count]="3" />
    } @else {
      @for (s of ended(); track s.id) {
        <app-stream-row [stream]="s" />
      } @empty {
        <app-empty heading="No ended streams yet" text="Replays can be added after a stream ends.">
          <a class="btn" routerLink="/dashboard/streams">My streams</a>
        </app-empty>
      }
    }`,
})
export class MyReplays {
  protected readonly mine = myStreams();
  protected readonly ended = computed(() => this.mine.list().filter((s) => s.status === 'ENDED'));
}
