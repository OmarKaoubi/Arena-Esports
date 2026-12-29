import { Component, computed, inject, input } from '@angular/core';
import { rxResource, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { timer } from 'rxjs';
import { errorMessage } from '../../core/errors';
import { StreamStatus, StreamSummary } from '../../models/api.models';
import { StreamApi } from '../../services/stream.api';
import { GameArt } from '../../shared/game-art';
import { StreamCard } from '../../shared/stream-card';
import { Thumbnail } from '../../shared/thumbnail';
import { EmptyState, LoadError, Skeletons, ViewerCounter } from '../../shared/ui';

interface Game { code: string; name: string; streams: number; viewers: number; }

/** Filters live in the URL, so they survive reloads and the back button. */
@Component({
  imports: [RouterLink, StreamCard, Thumbnail, EmptyState, LoadError, Skeletons, ViewerCounter],
  templateUrl: './discover.html',
})
export class Discover {
  private readonly api = inject(StreamApi);
  private readonly router = inject(Router);
  protected readonly art = inject(GameArt);

  readonly q = input<string>();
  readonly game = input<string>();
  readonly show = input<string>();
  readonly sort = input<string>();
  readonly page = input<string>();

  private readonly tick = toSignal(timer(0, 15000), { initialValue: 0 });
  private readonly query = computed(() => ({
    status: this.show() === 'ended' ? ('ENDED' as StreamStatus) : this.show() === 'all' ? undefined : ('LIVE' as StreamStatus),
    gameCode: this.game() || undefined,
    q: this.q() || undefined,
    sort: this.sort() === 'recent' || this.show() === 'ended' ? ('recent' as const) : ('viewers' as const),
    page: Math.max(0, Number(this.page() ?? 0) || 0),
    size: 12,
  }));

  protected readonly results = rxResource({
    params: () => this.query(),
    stream: ({ params }) => this.api.list(params),
  });
  private readonly live = rxResource({ params: () => this.tick(), stream: () => this.api.allLive() });

  protected readonly filtered = computed(() => !!(this.q() || this.game() || this.show()));
  protected readonly featured = computed<StreamSummary | undefined>(() =>
    this.filtered() || !this.live.hasValue() ? undefined : this.live.value()[0],
  );
  protected readonly games = computed<Game[]>(() => {
    const byCode = new Map<string, Game>();
    for (const s of this.live.hasValue() ? this.live.value() : []) {
      const game = byCode.get(s.gameCode) ?? { code: s.gameCode, name: s.gameName, streams: 0, viewers: 0 };
      game.streams++;
      game.viewers += s.viewerCount;
      byCode.set(s.gameCode, game);
    }
    return [...byCode.values()].sort((a, b) => b.viewers - a.viewers || b.streams - a.streams).slice(0, 8);
  });
  protected readonly errorText = computed(() => errorMessage(this.results.error()));
  protected readonly gameName = computed(
    () => this.games().find((g) => g.code === this.game())?.name ?? this.game(),
  );

  constructor() {
    // refresh counts without showing the loading state again
    toObservable(this.tick).subscribe((n) => { if (n > 0) this.results.reload(); });
  }

  protected set(params: Record<string, string | number | null>): void {
    void this.router.navigate([], {
      queryParams: { page: null, ...params },
      queryParamsHandling: 'merge',
    });
  }
}
