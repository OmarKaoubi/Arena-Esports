import { Injectable, inject, signal } from '@angular/core';
import { errorMessage } from '../../core/errors';
import { ToastService } from '../../core/toast.service';
import { StreamResponse } from '../../models/api.models';
import { StreamApi } from '../../services/stream.api';
import { Confirm } from '../../shared/confirm-dialog';

/** Start and stop, shared by the dashboard pages. */
@Injectable({ providedIn: 'root' })
export class StreamActions {
  private readonly api = inject(StreamApi);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(Confirm);
  readonly busy = signal<string | null>(null);

  start(stream: StreamResponse, done: () => void): void {
    this.run(stream.id, this.api.start(stream.id), 'You are live', done);
  }

  async stop(stream: StreamResponse, done: () => void): Promise<void> {
    const ok = await this.confirm.ask({
      heading: 'End this stream?',
      text: stream.playback
        ? 'An ended stream cannot be restarted. OBS is disconnected; press Stop Streaming there too.'
        : 'An ended stream cannot be restarted. Stop OBS as well.',
      action: 'End stream',
    });
    if (ok) this.run(stream.id, this.api.stop(stream.id), 'Stream ended', done);
  }

  private run(id: string, request: ReturnType<StreamApi['start']>, message: string, done: () => void): void {
    this.busy.set(id);
    request.subscribe({
      next: () => { this.busy.set(null); this.toast.success(message); done(); },
      error: (e) => { this.busy.set(null); this.toast.error(errorMessage(e)); done(); },
    });
  }
}
