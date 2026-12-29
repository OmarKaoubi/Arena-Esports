import { Component, DestroyRef, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/errors';
import { ToastService } from '../../core/toast.service';
import { ChatMessage, StreamResponse } from '../../models/api.models';
import { ChatApi } from '../../services/chat.api';
import { RealtimeService, Room } from '../../services/realtime.service';
import { StreamApi } from '../../services/stream.api';
import { ChatLog } from '../../shared/chat-log';
import { ChatPanel } from '../../shared/chat-panel';
import { Confirm } from '../../shared/confirm-dialog';
import { LoadError, StatusTag } from '../../shared/ui';

/** Moderation reads the chat without joining as a viewer. */
@Component({
  selector: 'app-moderation-view',
  imports: [RouterLink, ChatPanel, LoadError, StatusTag],
  template: `
    <p><a class="link" routerLink="/admin">Back to admin</a></p>
    @if (loadError()) {
      <app-load-error [message]="loadError()" (retry)="load()" />
    } @else if (stream(); as s) {
      <div class="section-head"><h1>Chat of {{ s.title }}</h1><app-status [status]="s.status" /></div>
      <p class="muted">By {{ s.streamerName }}. Deleted messages disappear for everyone at once.</p>
      <app-chat-panel class="moderation-chat" [messages]="messages()" [open]="s.status === 'LIVE'" [online]="room()?.online() ?? false"
                      [hasOlder]="nextBefore() !== null" [moderate]="true" (older)="older()" (send)="send($event)" (remove)="remove($event)" />
    }`,
})
export class ModerationView implements OnInit {
  readonly id = input.required<string>();
  private readonly streams = inject(StreamApi);
  private readonly api = inject(ChatApi);
  private readonly realtime = inject(RealtimeService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(Confirm);

  protected readonly stream = signal<StreamResponse | null>(null);
  protected readonly loadError = signal('');
  protected readonly messages = signal<ChatMessage[]>([]);
  protected readonly nextBefore = signal<number | null>(null);
  protected readonly room = signal<Room | null>(null);
  private readonly log = new ChatLog();
  private loaded = false;

  constructor() {
    inject(DestroyRef).onDestroy(() => this.room()?.close());
  }

  ngOnInit(): void {
    this.load();
    this.history();
    this.room.set(
      this.realtime.open(this.id(), {
        chat: (event) => this.messages.set(this.log.apply([event])),
        status: () => this.load(),
        error: (message) => this.toast.error(message),
        connected: () => this.history(),
      }),
    );
  }

  protected load(): void {
    this.loadError.set('');
    this.streams.get(this.id()).subscribe({
      next: (s) => this.stream.set(s),
      error: (e) => this.loadError.set(errorMessage(e)),
    });
  }

  protected older(): void {
    this.api.history(this.id(), this.nextBefore() ?? undefined).subscribe({
      next: (page) => { this.messages.set(this.log.apply(page.items)); this.nextBefore.set(page.nextBefore); },
      error: (e) => this.toast.error(errorMessage(e)),
    });
  }

  protected send(text: string): void {
    if (!this.room()?.send(text)) this.toast.error('Chat is reconnecting. Your message was not sent.');
  }

  protected async remove(message: ChatMessage): Promise<void> {
    const ok = await this.confirm.ask({ heading: 'Delete this message?', text: `${message.senderName}: “${message.content}”`, action: 'Delete message' });
    if (!ok) return;
    this.api.delete(message.id).subscribe({
      next: () => { this.messages.set(this.log.apply([{ id: message.id, deleted: true }])); this.toast.success('Message deleted'); },
      error: (e) => this.toast.error(errorMessage(e)),
    });
  }

  private history(): void {
    this.api.history(this.id()).subscribe({
      next: (page) => {
        this.messages.set(this.log.apply(page.items));
        if (!this.loaded) this.nextBefore.set(page.nextBefore);
        this.loaded = true;
      },
      error: () => undefined,
    });
  }
}

@Component({
  imports: [ModerationView],
  template: `@for (current of [id()]; track current) { <app-moderation-view [id]="current" /> }`,
})
export class ModerationPage {
  readonly id = input.required<string>();
}
