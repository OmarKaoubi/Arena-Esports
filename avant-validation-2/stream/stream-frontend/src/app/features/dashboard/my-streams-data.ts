import { computed, inject } from '@angular/core';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { interval } from 'rxjs';
import { errorMessage } from '../../core/errors';
import { StreamApi } from '../../services/stream.api';

/** The signed-in player's streams, refreshed every 15 seconds. Call from a constructor or field. */
export function myStreams() {
  const api = inject(StreamApi);
  const data = rxResource({ stream: () => api.mine() });
  interval(15000).pipe(takeUntilDestroyed()).subscribe(() => data.reload());
  return {
    data,
    list: computed(() => (data.hasValue() ? data.value() : [])),
    errorText: computed(() => errorMessage(data.error())),
  };
}
