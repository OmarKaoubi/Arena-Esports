import { Clipboard } from '@angular/cdk/clipboard';
import { Component, DestroyRef, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/errors';
import { ToastService } from '../../core/toast.service';
import { BroadcastKeys } from '../../services/broadcast-keys';
import { StreamApi } from '../../services/stream.api';
import { Confirm } from '../../shared/confirm-dialog';
import { Icon } from '../../shared/icon';
import { NativePlayer } from '../../shared/native-player';
import { LoadError, StatusTag } from '../../shared/ui';
import { StreamActions } from './stream-actions';

const REFRESH_MS = 3000;

/** Everything a creator needs to broadcast from OBS. The backend answers its owner only. */
@Component({
  imports: [RouterLink, Icon, LoadError, StatusTag, NativePlayer],
  template: `
    @if (stream.error() || (info.error() && !info.hasValue())) {
      <app-load-error [message]="errorText()" (retry)="reload()" />
    } @else if (stream.hasValue() && latest(); as b) {
      @let s = stream.value()!;
      <div class="section-head">
        <div><h1>OBS setup</h1><p class="muted">{{ s.title }}</p></div>
        <a class="btn" [routerLink]="['/streams', s.id]">Open watch page</a>
      </div>
      <div class="editor">
        <div>
          <section class="panel" style="margin-top: 0">
            <h2>Connection</h2>
            <p class="media-state" role="status" [class.online]="b.mediaState === 'ONLINE'" [class.interrupted]="b.mediaState === 'INTERRUPTED'">{{ connection() }}</p>
            <p><app-status [status]="b.status" /></p>
            <div class="actions">
              @if (b.status === 'CREATED') {
                <button type="button" class="btn btn-primary" [disabled]="actions.busy() === s.id" (click)="actions.start(s, refresh)"><app-icon name="play" />Go live now</button>
              }
              @if (b.status === 'LIVE') {
                <button type="button" class="btn btn-danger" [disabled]="actions.busy() === s.id" (click)="actions.stop(s, refresh)"><app-icon name="stop" />End stream</button>
              }
              @if (b.status === 'ENDED') {
                <a class="btn" [routerLink]="['/streams', s.id, 'replays']"><app-icon name="film" />Replays</a>
                <a class="btn btn-primary" routerLink="/dashboard/streams/new">New stream</a>
              }
            </div>
            @if (b.status === 'CREATED') { <p class="hint">You do not have to press anything here: the stream goes live as soon as OBS sends video.</p> }
          </section>

          @if (b.status !== 'ENDED') {
            <section class="panel">
              <h2>Settings for OBS</h2>
              <label class="field-name" for="server">Server</label>
              <div class="copy-field">
                <input id="server" readonly [value]="b.serverUrl" />
                <button type="button" class="btn" (click)="copy(b.serverUrl, 'Server address copied')"><app-icon name="copy" />Copy</button>
              </div>
              <label class="field-name" for="key">Stream key</label>
              @if (key(); as value) {
                <div class="copy-field">
                  <input id="key" readonly autocomplete="off" [type]="visible() ? 'text' : 'password'" [value]="value" />
                  <button type="button" class="btn" (click)="visible.set(!visible())">{{ visible() ? 'Hide' : 'Show' }}</button>
                  <button type="button" class="btn" (click)="copy(value, 'Stream key copied')"><app-icon name="copy" />Copy</button>
                </div>
                <p class="banner">Copy the key now. It is not stored, so it disappears when you reload this page. Anyone who has it can broadcast as you.</p>
              } @else {
                <p class="hint" id="key">Your key was shown once and is not stored. If OBS already has it, nothing to do. Otherwise, generate a new one.</p>
              }
              <button type="button" class="btn" [disabled]="busy()" (click)="regenerate()"><app-icon name="refresh" />Generate a new key</button>
            </section>
          }
        </div>
        <aside>
          @if (b.status === 'LIVE' && s.playback) {
            <app-native-player [playback]="playback()!" [live]="true" title="Preview of your stream" />
            <p class="hint">This is what viewers see.</p>
          }
          <div class="panel guide">
            <h2>Steps in OBS Studio</h2>
            <ol>@for (step of b.instructions; track step) { <li>{{ step }}</li> }</ol>
            <p class="hint">If OBS loses its connection, it has {{ b.reconnectGraceSeconds }} seconds to come back before the stream ends. An ended stream cannot be restarted.</p>
            <p class="hint">{{ b.recordingEnabled ? 'This stream is recorded. The replay appears a few moments after it ends.' : 'This stream is not recorded.' }}</p>
          </div>
        </aside>
      </div>
    } @else {
      <div class="skeleton player-skeleton" aria-label="Loading"></div>
    }`,
})
export class BroadcastPage {
  readonly id = input.required<string>();

  private readonly api = inject(StreamApi);
  private readonly keys = inject(BroadcastKeys);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(Confirm);
  private readonly clipboard = inject(Clipboard);
  protected readonly actions = inject(StreamActions);

  protected readonly stream = rxResource({ params: () => this.id(), stream: ({ params }) => this.api.get(params) });
  protected readonly info = rxResource({ params: () => this.id(), stream: ({ params }) => this.api.broadcast(params) });
  /** A failed refresh keeps the last known state on screen instead of blanking the page. */
  protected readonly latest = linkedSignal<ReturnType<typeof this.current>, ReturnType<typeof this.current>>({
    source: () => this.current(),
    computation: (now, previous) => now ?? previous?.value ?? null,
  });
  protected readonly playback = computed(() => {
    const playback = this.stream.value()?.playback;
    return playback ? { ...playback, mediaState: this.latest()?.mediaState ?? playback.mediaState } : null;
  });
  protected readonly key = linkedSignal(() => this.keys.get(this.id()));
  protected readonly visible = signal(false);
  protected readonly busy = signal(false);
  protected readonly errorText = computed(() => errorMessage(this.stream.error() ?? this.info.error()));

  protected readonly connection = computed(() => {
    const info = this.latest();
    switch (info?.mediaState) {
      case 'ONLINE': return 'Receiving video from OBS';
      case 'INTERRUPTED': return `OBS dropped out. Waiting up to ${info.reconnectGraceSeconds} seconds for it to come back`;
      case 'OFFLINE': return 'Broadcast finished';
      default: return 'Waiting for OBS to connect';
    }
  });

  constructor() {
    const timer = setInterval(() => {
      if (this.latest()?.status !== 'ENDED' && !this.info.isLoading()) this.info.reload();
    }, REFRESH_MS);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  protected readonly refresh = () => { this.info.reload(); };

  protected reload(): void {
    this.stream.reload();
    this.info.reload();
  }

  protected copy(text: string, message: string): void {
    if (this.clipboard.copy(text)) this.toast.success(message);
    else this.toast.error('Your browser did not allow copying. Select the text and copy it yourself.');
  }

  protected async regenerate(): Promise<void> {
    const live = this.latest()?.status === 'LIVE';
    const ok = await this.confirm.ask({
      heading: 'Generate a new stream key?',
      text: live
        ? 'The current key stops working and OBS is disconnected now. Paste the new key into OBS and start again quickly, or the stream ends.'
        : 'The current key stops working. You will have to paste the new one into OBS.',
      action: 'Generate key',
    });
    if (!ok) return;
    this.busy.set(true);
    this.api.regenerateKey(this.id()).subscribe({
      next: (info) => {
        this.busy.set(false);
        this.keys.remember(info);
        this.key.set(info.streamKey);
        this.toast.success('New stream key ready');
        this.info.reload();
      },
      error: (e) => { this.busy.set(false); this.toast.error(errorMessage(e)); },
    });
  }

  private current() {
    return this.info.hasValue() ? this.info.value() : null;
  }
}
