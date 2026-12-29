import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { forkJoin, interval } from 'rxjs';
import { errorMessage } from '../../core/errors';
import { ToastService } from '../../core/toast.service';
import { StreamStatus, StreamSummary } from '../../models/api.models';
import { StreamApi } from '../../services/stream.api';
import { Confirm } from '../../shared/confirm-dialog';
import { DurationPipe } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { EmptyState, LoadError, StatusTag } from '../../shared/ui';

@Component({
  imports: [DatePipe, DurationPipe, RouterLink, Icon, EmptyState, LoadError, StatusTag],
  templateUrl: './admin.html',
})
export class Admin {
  private readonly api = inject(StreamApi);
  private readonly router = inject(Router);
  private readonly confirm = inject(Confirm);
  private readonly toast = inject(ToastService);

  readonly q = input<string>();
  readonly status = input<StreamStatus>();
  readonly page = input<string>();

  private readonly query = computed(() => ({
    q: this.q(), status: this.status(), page: Math.max(0, Number(this.page() ?? 0) || 0), size: 15,
  }));
  protected readonly results = rxResource({ params: () => this.query(), stream: ({ params }) => this.api.list(params) });
  protected readonly stats = rxResource({
    stream: () => forkJoin({ all: this.api.list({ size: 1 }), live: this.api.allLive(), records: this.api.adminTotal() }),
  });
  protected readonly summary = computed(() => {
    if (!this.stats.hasValue()) return null;
    const { all, live, records } = this.stats.value();
    return {
      streams: all.totalElements,
      live: live.length,
      viewers: live.reduce((n, s) => n + s.viewerCount, 0),
      removed: Math.max(0, records - all.totalElements),
    };
  });
  protected readonly errorText = computed(() => errorMessage(this.results.error()));

  constructor() {
    interval(15000).pipe(takeUntilDestroyed()).subscribe(() => this.refresh());
  }

  protected set(params: Record<string, string | number | null>): void {
    void this.router.navigate([], { queryParams: { page: null, ...params }, queryParamsHandling: 'merge' });
  }

  protected async remove(stream: StreamSummary): Promise<void> {
    const live = stream.status === 'LIVE' ? ' It is live and will be ended first.' : '';
    const ok = await this.confirm.ask({
      heading: 'Delete this stream?',
      text: `“${stream.title}” by ${stream.streamerName} will be hidden from everyone.${live}`,
      action: 'Delete stream',
    });
    if (!ok) return;
    this.api.adminDelete(stream.id).subscribe({
      next: () => { this.toast.success('Stream deleted'); this.refresh(); },
      error: (e) => this.toast.error(errorMessage(e)),
    });
  }

  private refresh(): void {
    this.results.reload();
    this.stats.reload();
  }
}
