import { Dialog } from '@angular/cdk/dialog';
import { Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/errors';
import { ToastService } from '../../core/toast.service';
import { ReplayResponse } from '../../models/api.models';
import { ReplayApi } from '../../services/replay.api';
import { StreamApi } from '../../services/stream.api';
import { Confirm } from '../../shared/confirm-dialog';
import { Icon } from '../../shared/icon';
import { ReplayCard } from '../../shared/replay-card';
import { ReplayDialog, ReplayDialogData } from '../../shared/replay-dialog';
import { EmptyState, LoadError, Skeletons } from '../../shared/ui';

@Component({
  imports: [RouterLink, ReplayCard, EmptyState, LoadError, Skeletons, Icon],
  template: `
    @if (stream.error() || replays.error()) {
      <app-load-error [message]="errorText()" (retry)="stream.reload(); replays.reload()" />
    } @else if (stream.hasValue() && replays.hasValue()) {
      @let s = stream.value();
      <div class="section-head">
        <div>
          <h1>Replays</h1>
          <p class="muted"><a class="link" [routerLink]="['/streams', s.id]">{{ s.title }}</a> by {{ s.streamerName }}</p>
        </div>
        @if (editable() && s.status === 'ENDED') {
          <button type="button" class="btn btn-primary" (click)="openDialog()"><app-icon name="plus" />Add replay</button>
        }
      </div>
      @if (editable() && s.status !== 'ENDED') { <p class="banner">You can add replays once this stream has ended.</p> }
      <div class="card-grid">
        @for (r of replays.value(); track r.id) {
          <app-replay-card [replay]="r" [editable]="editable()" (edit)="openDialog(r)" (remove)="remove(r)" />
        }
      </div>
      @if (!replays.value().length) { <app-empty heading="No replays yet" [text]="s.playback?.recordingEnabled ? 'The recording appears here a few moments after the stream ends.' : 'Replays appear here once the streamer adds a video link.'" /> }
    } @else {
      <app-skeletons [count]="3" />
    }`,
})
export class Replays {
  readonly id = input.required<string>();
  private readonly auth = inject(AuthService);
  private readonly streamApi = inject(StreamApi);
  private readonly api = inject(ReplayApi);
  private readonly dialog = inject(Dialog);
  private readonly confirm = inject(Confirm);
  private readonly toast = inject(ToastService);

  protected readonly stream = rxResource({ params: () => this.id(), stream: ({ params }) => this.streamApi.get(params) });
  protected readonly replays = rxResource({ params: () => this.id(), stream: ({ params }) => this.api.list(params) });
  protected readonly editable = computed(
    () => this.stream.hasValue() && this.auth.canStream() && (this.auth.isAdmin() || this.auth.owns(this.stream.value().streamerId)),
  );
  protected readonly errorText = computed(() => errorMessage(this.stream.error() ?? this.replays.error()));

  protected openDialog(replay?: ReplayResponse): void {
    const data: ReplayDialogData = { streamId: this.id(), platform: this.stream.value()!.platform, replay };
    this.dialog.open<ReplayResponse>(ReplayDialog, { data, ariaLabelledBy: 'replay-title' }).closed.subscribe((saved) => {
      if (!saved) return;
      this.toast.success(replay ? 'Replay saved' : 'Replay added');
      this.replays.reload();
    });
  }

  protected async remove(replay: ReplayResponse): Promise<void> {
    const ok = await this.confirm.ask({ heading: 'Delete this replay?', text: replay.platform === 'NATIVE' ? `“${replay.title}” will be removed and its video deleted for good.` : `“${replay.title}” will be removed. The video stays on the platform.`, action: 'Delete replay' });
    if (!ok) return;
    this.api.delete(replay.id).subscribe({
      next: () => { this.toast.success('Replay deleted'); this.replays.reload(); },
      error: (e) => this.toast.error(errorMessage(e)),
    });
  }
}
