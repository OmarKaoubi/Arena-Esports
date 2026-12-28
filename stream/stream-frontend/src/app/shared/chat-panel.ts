import { DatePipe } from '@angular/common';
import { Component, ElementRef, afterRenderEffect, inject, input, output, signal, viewChild } from '@angular/core';
import { AuthService } from '../core/auth.service';
import { ChatMessage } from '../models/api.models';
import { Icon } from './icon';

@Component({
  selector: 'app-chat-panel',
  imports: [DatePipe, Icon],
  template: `
    <section class="chat" aria-label="Stream chat">
      <header class="chat-head">
        <h2>Chat</h2>
        <span class="conn" [class.on]="online()">{{ online() ? 'Connected' : 'Reconnecting' }}</span>
      </header>
      <div class="chat-log" #log (scroll)="onScroll()" tabindex="0" role="log">
        @if (hasOlder()) {
          <button type="button" class="btn btn-small" (click)="loadOlder()">Load older messages</button>
        }
        @for (m of messages(); track m.id) {
          <p class="msg">
            <time [attr.datetime]="m.sentAt">{{ m.sentAt | date: 'HH:mm' }}</time>
            <strong [style.color]="colour(m.senderName)">{{ m.senderName }}</strong>
            <span>{{ m.content }}</span>
            @if (moderate()) {
              <button type="button" class="icon-btn msg-delete" [attr.aria-label]="'Delete message from ' + m.senderName"
                      (click)="remove.emit(m)"><app-icon name="trash" /></button>
            }
          </p>
        } @empty {
          <p class="muted chat-empty">{{ open() ? 'No messages yet. Say hello.' : 'No messages.' }}</p>
        }
      </div>
      <footer class="chat-foot">
        @if (!open()) {
          <p class="muted">Chat is closed because this stream is not live.</p>
        } @else if (!auth.loggedIn()) {
          <button type="button" class="btn btn-primary block" (click)="auth.login()">Log in to chat</button>
        } @else if (!auth.canChat()) {
          <p class="muted">Your account can read the chat but not send messages.</p>
        } @else {
          <form (submit)="submit($event)">
            <input #box [value]="draft()" (input)="draft.set(box.value)" maxlength="500" placeholder="Send a message" aria-label="Message" autocomplete="off" />
            <button type="submit" class="btn btn-primary" [disabled]="!draft().trim() || !online()" aria-label="Send message"><app-icon name="send" /></button>
          </form>
          @if (draft().length > 400) { <p class="muted counter">{{ draft().length }}/500</p> }
        }
      </footer>
    </section>`,
})
export class ChatPanel {
  protected readonly auth = inject(AuthService);
  readonly messages = input.required<ChatMessage[]>();
  readonly open = input(true);
  readonly online = input(false);
  readonly hasOlder = input(false);
  readonly moderate = input(false);
  readonly older = output<void>();
  readonly send = output<string>();
  readonly remove = output<ChatMessage>();

  readonly draft = signal('');
  private lastSent = '';
  private readonly log = viewChild.required<ElementRef<HTMLElement>>('log');
  private atBottom = true;
  private heightBeforeOlder: number | null = null;

  constructor() {
    afterRenderEffect(() => {
      this.messages();
      const el = this.log().nativeElement;
      if (this.heightBeforeOlder !== null && el.scrollHeight > this.heightBeforeOlder) {
        el.scrollTop += el.scrollHeight - this.heightBeforeOlder; // keep the reader's place
        this.heightBeforeOlder = null;
      } else if (this.atBottom) {
        el.scrollTop = el.scrollHeight;
      }
    });
  }

  /** Puts back the text of a message the server refused. */
  restoreDraft(): void {
    if (!this.draft()) this.draft.set(this.lastSent);
  }

  protected submit(event: Event): void {
    event.preventDefault();
    const text = this.draft().trim();
    if (!text || !this.online()) return;
    this.lastSent = text;
    this.atBottom = true;
    this.send.emit(text);
    this.draft.set('');
  }

  protected loadOlder(): void {
    this.heightBeforeOlder = this.log().nativeElement.scrollHeight;
    this.older.emit();
  }

  protected onScroll(): void {
    const el = this.log().nativeElement;
    this.atBottom = el.scrollHeight - el.scrollTop - el.clientHeight < 60;
  }

  protected colour(name: string): string {
    let hash = 0;
    for (const c of name) hash = (hash * 31 + c.charCodeAt(0)) % 360;
    return `hsl(${hash} 75% 72%)`;
  }
}
