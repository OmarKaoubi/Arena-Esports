import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnInit, computed, inject, input, signal, viewChild } from '@angular/core';
import { RouterLink } from '@angular/router';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/errors';
import { ToastService } from '../../core/toast.service';
import { ChatDeleted, ChatMessage, PLATFORM_LABEL, StreamResponse } from '../../models/api.models';
import { ChatApi } from '../../services/chat.api';
import { RealtimeService, Room } from '../../services/realtime.service';
import { StreamApi } from '../../services/stream.api';
import { ViewerApi } from '../../services/viewer.api';
import { ChatLog } from '../../shared/chat-log';
import { ChatPanel } from '../../shared/chat-panel';
import { DurationPipe } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { NativePlayer } from '../../shared/native-player';
import { StreamPlayer } from '../../shared/stream-player';
import { LoadError, StatusTag, ViewerCounter } from '../../shared/ui';

const HEARTBEAT_MS = 20_000; // the backend drops viewers after 60 s of silence

@Component({
  selector: 'app-watch-view',
  imports: [DatePipe, DurationPipe, RouterLink, ChatPanel, StreamPlayer, NativePlayer, StatusTag, ViewerCounter, LoadError, Icon],
  templateUrl: './watch.html',
})
export class WatchView implements OnInit {
  readonly id = input.required<string>();

  protected readonly auth = inject(AuthService);
  private readonly streams = inject(StreamApi);
  private readonly chatApi = inject(ChatApi);
  private readonly viewers = inject(ViewerApi);
  private readonly realtime = inject(RealtimeService);
  private readonly toast = inject(ToastService);

  protected readonly stream = signal<StreamResponse | null>(null);
  protected readonly loadError = signal('');
  protected readonly viewerCount = signal(0);
  protected readonly messages = signal<ChatMessage[]>([]);
  protected readonly nextBefore = signal<number | null>(null);
  protected readonly room = signal<Room | null>(null);
  private readonly chat = viewChild(ChatPanel);
  private readonly log = new ChatLog();
  private historyLoaded = false;
  private joined = false;
  private destroyed = false;

  protected readonly live = computed(() => this.stream()?.status === 'LIVE');
  protected readonly platform = computed(() => PLATFORM_LABEL[this.stream()?.platform ?? 'TWITCH']);
  protected readonly sites = environment.sites;
  protected readonly owner = computed(() => this.auth.owns(this.stream()?.streamerId ?? ''));

  constructor() {
    const heartbeat = setInterval(() => this.presence(), HEARTBEAT_MS);
    const onHide = () => this.leave();
    const onShow = () => this.presence();
    addEventListener('pagehide', onHide);
    addEventListener('pageshow', onShow);
    inject(DestroyRef).onDestroy(() => {
      this.destroyed = true;
      clearInterval(heartbeat);
      removeEventListener('pagehide', onHide);
      removeEventListener('pageshow', onShow);
      this.leave();
      this.room()?.close();
    });
  }

  ngOnInit(): void {
    this.load(true);
  }

  protected load(first = false): void {
    this.loadError.set('');
    this.streams.get(this.id()).subscribe({
      next: (stream) => {
        if (this.destroyed) return;
        this.stream.set(stream);
        this.viewerCount.set(stream.viewerCount);
        this.presence();
        if (first || !this.room()) this.connect();
      },
      error: (e) =>
        this.loadError.set(
          e instanceof HttpErrorResponse && (e.status === 404 || e.status === 400)
            ? 'This stream does not exist or was removed.'
            : errorMessage(e),
        ),
    });
  }

  protected send(text: string): void {
    if (!this.room()?.send(text)) {
      this.toast.error('Chat is reconnecting. Your message was not sent.');
      this.chat()?.restoreDraft();
    }
  }

  protected older(): void {
    const before = this.nextBefore();
    if (before === null) return;
    this.chatApi.history(this.id(), before).subscribe({
      next: (page) => {
        this.messages.set(this.log.apply(page.items));
        this.nextBefore.set(page.nextBefore);
      },
      error: (e) => this.toast.error(errorMessage(e)),
    });
  }

  private connect(): void {
    this.room()?.close();
    this.history();
    this.room.set(
      this.realtime.open(this.id(), {
        chat: (event: ChatMessage | ChatDeleted) => this.messages.set(this.log.apply([event])),
        viewers: (event) => this.viewerCount.set(event.count),
        status: (event) => {
          // A native stream also reports when its video drops out or returns; the player shows that
          if (event.status !== this.stream()?.status) this.toast.success('The stream status changed.');
          this.load();
        },
        error: (message) => {
          this.toast.error(message);
          this.chat()?.restoreDraft();
        },
        connected: () => this.history(), // fills the gap after a reconnection
      }),
    );
  }

  private history(): void {
    this.chatApi.history(this.id()).subscribe({
      next: (page) => {
        this.messages.set(this.log.apply(page.items));
        if (!this.historyLoaded) this.nextBefore.set(page.nextBefore);
        this.historyLoaded = true;
      },
      error: (e) => this.toast.error(errorMessage(e)),
    });
  }

  /** Joins (or heartbeats) when logged in; anonymous visitors only read the count. */
  private presence(): void {
    if (this.destroyed || !this.live()) return;
    const request = this.auth.loggedIn() ? this.viewers.join(this.id()) : this.viewers.count(this.id());
    request.subscribe({
      next: (result) => {
        this.viewerCount.set(result.count);
        if (this.auth.loggedIn()) {
          this.joined = true;
          if (this.destroyed) this.leave();
        }
      },
      error: () => undefined, // the next heartbeat retries
    });
  }

  private leave(): void {
    if (this.joined && this.live()) this.viewers.leave(this.id());
    this.joined = false;
  }
}

/** Recreates the view when the route id changes, so no chat or viewer state leaks between streams. */
@Component({
  imports: [WatchView],
  template: `@for (current of [id()]; track current) { <app-watch-view [id]="current" /> }`,
})
export class WatchPage {
  readonly id = input.required<string>();
}
