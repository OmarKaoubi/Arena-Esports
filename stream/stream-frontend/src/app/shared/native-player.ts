import { Component, DestroyRef, ElementRef, computed, effect, inject, input, signal, untracked, viewChild } from '@angular/core';
import { PlaybackInfo } from '../models/api.models';
import { Icon } from './icon';
import { PlayerBackends, PlayerConnection } from './player-backends';

type Mode = 'webrtc' | 'hls';

/** Without a new picture for this long, the connection counts as lost. */
const STALL_MS = 4000;
/** WebRTC gets this long, or this many failures, to show a picture before HLS takes over. */
const WEBRTC_PATIENCE_MS = 10_000;
const WEBRTC_FAILURES = 3;
const CHECK_MS = 500;

/** Plays a native stream: WebRTC first, HLS when WebRTC cannot get through. */
@Component({
  selector: 'app-native-player',
  imports: [Icon],
  template: `
    <div class="player native-player">
      <video #video controls autoplay playsinline [muted]="muted()" [attr.aria-label]="title()" (volumechange)="muted.set(video.muted)"></video>
      @switch (state()) {
        @case ('offline') {
          <div class="player-cover"><h2>Offline</h2><p class="muted">{{ ended() ? 'This broadcast is over.' : 'The broadcast has not started yet.' }}</p></div>
        }
        @case ('interrupted') {
          <div class="player-cover" role="status"><h2>Signal lost</h2><p class="muted">The streamer dropped out. Waiting for the video to come back.</p></div>
        }
        @case ('connecting') {
          <div class="player-cover" role="status"><h2>Connecting</h2></div>
        }
        @case ('reconnecting') {
          <div class="player-cover" role="status"><h2>Reconnecting</h2></div>
        }
        @case ('playing') {
          <div class="player-tools">
            @if (muted()) { <button type="button" class="btn btn-small btn-primary" (click)="unmute()">Turn sound on</button> }
            <button type="button" class="btn btn-small" (click)="switchMode()"
                    [title]="mode() === 'webrtc' ? 'Switch to HLS: more delay, more stable' : 'Switch to WebRTC: less delay'">
              {{ mode() === 'webrtc' ? 'Low latency' : 'Standard latency' }}
            </button>
            <button type="button" class="btn btn-small" (click)="fullscreen()"><app-icon name="out" />Full screen</button>
          </div>
        }
      }
    </div>`,
})
export class NativePlayer {
  readonly playback = input.required<PlaybackInfo>();
  readonly live = input.required<boolean>();
  readonly title = input('Live video');

  private readonly backends = inject(PlayerBackends);
  private readonly video = viewChild.required<ElementRef<HTMLVideoElement>>('video');

  protected readonly mode = signal<Mode>('webrtc');
  /** Browsers only start a video by themselves without sound. */
  protected readonly muted = signal(true);
  protected readonly ended = computed(() => this.playback().mediaState === 'OFFLINE');
  private readonly moving = signal(false);
  private readonly played = signal(false);

  protected readonly state = computed(() => {
    if (!this.live()) return 'offline';
    if (this.moving()) return 'playing';
    if (this.playback().mediaState === 'INTERRUPTED') return 'interrupted';
    return this.played() ? 'reconnecting' : 'connecting';
  });

  // Strings, so that reloading the stream details does not restart the video
  private readonly source = computed(() =>
    this.live() ? (this.mode() === 'webrtc' ? this.playback().webrtcUrl : this.playback().hlsUrl) : null,
  );

  private connection: PlayerConnection | null = null;
  private attempt = 0;
  private failures = 0;
  private lastFrames = 0;
  private lastProgress = 0;
  /** When the current way of playing last had a fair chance: since it started, or since the video returned. */
  private waitingSince = 0;

  constructor() {
    effect(() => {
      const url = this.source();
      const video = this.video().nativeElement;
      untracked(() => void this.connect(url, this.mode(), video));
    });
    const timer = setInterval(() => this.watch(), CHECK_MS);
    inject(DestroyRef).onDestroy(() => {
      clearInterval(timer);
      this.disconnect();
    });
  }

  private async connect(url: string | null, mode: Mode, video: HTMLVideoElement): Promise<void> {
    this.disconnect();
    if (!url) return;
    this.waitingSince = Date.now();
    const attempt = this.attempt;
    const connection = await this.backends[mode](video, url, { error: () => this.failed(attempt) });
    // The page may have moved on while the player was loading
    if (attempt === this.attempt) this.connection = connection;
    else connection.close();
  }

  private disconnect(): void {
    this.attempt++;
    this.connection?.close();
    this.connection = null;
    this.moving.set(false);
    this.failures = 0;
    this.lastFrames = this.frames();
  }

  private failed(attempt: number): void {
    if (attempt !== this.attempt) return;
    this.failures++;
    this.moving.set(false);
    this.lastFrames = this.frames();
  }

  /** Pictures shown so far. The clock of the video says nothing: with WebRTC it runs on without any picture. */
  private frames(): number {
    return this.video().nativeElement.getVideoPlaybackQuality?.().totalVideoFrames ?? 0;
  }

  /** Notices the first picture, a frozen picture, and a WebRTC connection that shows nothing. */
  private watch(): void {
    if (!this.source()) return;
    const now = Date.now();
    const video = this.video().nativeElement;
    const frames = this.frames();
    // Paused by the viewer, or autoplay refused: keep the controls within reach
    if (frames !== this.lastFrames || (video.paused && video.readyState >= 2)) {
      this.lastFrames = frames;
      this.lastProgress = now;
      this.failures = 0;
      this.moving.set(true);
      this.played.set(true);
    } else if (document.hidden) {
      this.lastProgress = now; // browsers do not draw in a background tab
    } else if (this.moving() && now - this.lastProgress > STALL_MS) {
      this.moving.set(false);
      this.waitingSince = now;
    }

    if (this.moving() || this.playback().mediaState !== 'ONLINE' || document.hidden) {
      this.waitingSince = now; // nothing to blame on the connection
      if (this.playback().mediaState !== 'ONLINE') this.failures = 0;
    } else if (this.mode() === 'webrtc' && (this.failures >= WEBRTC_FAILURES || now - this.waitingSince > WEBRTC_PATIENCE_MS)) {
      this.mode.set('hls');
    }
  }

  protected switchMode(): void {
    this.mode.update((m) => (m === 'webrtc' ? 'hls' : 'webrtc'));
  }

  protected unmute(): void {
    const video = this.video().nativeElement;
    video.muted = false;
    this.muted.set(false);
    video.play()?.catch(() => undefined);
  }

  protected fullscreen(): void {
    const video = this.video().nativeElement as HTMLVideoElement & { webkitEnterFullscreen?: () => void };
    if (video.requestFullscreen) void video.requestFullscreen().catch(() => undefined);
    else video.webkitEnterFullscreen?.(); // iPhone
  }
}
