import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { StreamStatus } from '../../models/api.models';
import { Icon } from '../../shared/icon';
import { EmptyState, LoadError, Skeletons } from '../../shared/ui';
import { myStreams } from './my-streams-data';
import { StreamRow } from './stream-row';

@Component({
  imports: [RouterLink, Icon, EmptyState, LoadError, Skeletons, StreamRow],
  template: `
    <div class="section-head">
      <h1>My streams</h1>
      <a class="btn btn-primary" routerLink="/dashboard/streams/new"><app-icon name="plus" />New stream</a>
    </div>
    <nav class="segmented" aria-label="Status">
      @for (t of tabs; track t.label) {
        <a [routerLink]="[]" [queryParams]="{ tab: t.value }" [attr.aria-current]="(tab() ?? null) === t.value ? 'page' : null">{{ t.label }} ({{ count(t.value) }})</a>
      }
    </nav>
    @if (mine.data.error()) {
      <app-load-error [message]="mine.errorText()" (retry)="mine.data.reload()" />
    } @else if (!mine.data.hasValue()) {
      <app-skeletons [count]="3" />
    } @else {
      @for (s of shown(); track s.id) {
        <app-stream-row [stream]="s" (changed)="mine.data.reload()" />
      } @empty {
        <app-empty heading="No streams here" text="Streams you create appear in this list.">
          <a class="btn" routerLink="/dashboard/streams/new">New stream</a>
        </app-empty>
      }
    }`,
})
export class MyStreams {
  readonly tab = input<StreamStatus>();
  protected readonly mine = myStreams();
  protected readonly tabs: { label: string; value: StreamStatus | null }[] = [
    { label: 'All', value: null }, { label: 'Live', value: 'LIVE' },
    { label: 'Not started', value: 'CREATED' }, { label: 'Ended', value: 'ENDED' },
  ];
  protected readonly shown = computed(() => this.mine.list().filter((s) => !this.tab() || s.status === this.tab()));

  protected count(status: StreamStatus | null): number {
    return this.mine.list().filter((s) => !status || s.status === status).length;
  }
}
