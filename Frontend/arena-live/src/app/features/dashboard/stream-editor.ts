import { Component, computed, inject, input, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { errorMessage, fieldErrors } from '../../core/errors';
import { ToastService } from '../../core/toast.service';
import { StreamCreated, StreamRequest } from '../../models/api.models';
import { BroadcastKeys } from '../../services/broadcast-keys';
import { StreamApi } from '../../services/stream.api';
import { EmptyState, LoadError } from '../../shared/ui';
import { StreamForm } from './stream-form';

@Component({
  imports: [RouterLink, StreamForm, LoadError, EmptyState],
  template: `
    <h1>{{ id() ? 'Edit stream' : 'New stream' }}</h1>
    @if (existing.error()) {
      <app-load-error [message]="loadError()" (retry)="existing.reload()" />
    } @else if (foreign()) {
      <app-empty heading="This is not your stream" text="Only its owner or an admin can edit it." />
    } @else if (id() && !existing.hasValue()) {
      <div class="skeleton player-skeleton" aria-label="Loading"></div>
    } @else {
      <div class="editor">
        <app-stream-form [initial]="existing.value() ?? null" [saving]="saving()" [error]="error()" [serverErrors]="errors()" (nativeMode)="native.set($event)" (save)="save($event)">
          <a class="btn" routerLink="/dashboard/streams">Cancel</a>
        </app-stream-form>
        <aside class="panel guide">
          <h2>Set up OBS Studio</h2>
          @if (native()) {
          <ol>
            <li>Create the stream. You get a server address and a private stream key.</li>
            <li>Paste both into OBS, in Settings, then Stream, with the service “Custom...”.</li>
            <li>Press Start Streaming in OBS. Your stream goes live here by itself.</li>
          </ol>
          <p class="banner">No Twitch or YouTube account is needed: the video goes from OBS to this site.</p>
          } @else {
          <ol>
            <li>Copy your Twitch channel link, or create a live video in YouTube Studio and copy its watch link.</li>
            <li>In OBS, open Settings, then Stream, and choose Twitch or YouTube.</li>
            <li>Connect your account in OBS, or paste the stream key into OBS only.</li>
            <li>Press Start Streaming in OBS.</li>
            <li>Come back here and start your stream.</li>
          </ol>
          <p class="banner">Never paste your stream key into this site. It is private and we never ask for it.</p>
          }
        </aside>
      </div>
    }`,
})
export class StreamEditor {
  readonly id = input<string>();
  private readonly api = inject(StreamApi);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  private readonly auth = inject(AuthService);
  private readonly keys = inject(BroadcastKeys);

  protected readonly existing = rxResource({ params: () => this.id(), stream: ({ params }) => this.api.get(params) });
  protected readonly foreign = computed(
    () => this.existing.hasValue() && !!this.existing.value() && !this.auth.isAdmin() && !this.auth.owns(this.existing.value()!.streamerId),
  );
  protected readonly loadError = computed(() => errorMessage(this.existing.error()));
  protected readonly native = signal(false);
  protected readonly saving = signal(false);
  protected readonly error = signal('');
  protected readonly errors = signal<Record<string, string>>({});

  protected save(body: StreamRequest): void {
    const id = this.id();
    this.saving.set(true);
    this.error.set('');
    this.errors.set({});
    (id ? this.api.update(id, body) : this.api.create(body)).subscribe({
      next: (saved: StreamCreated) => {
        this.toast.success(id ? 'Changes saved' : 'Stream created');
        if (saved.broadcast) {
          this.keys.remember(saved.broadcast);
          void this.router.navigate(['/dashboard/streams', saved.id, 'broadcast']);
        } else {
          void this.router.navigate(['/dashboard/streams']);
        }
      },
      error: (e) => {
        this.saving.set(false);
        this.error.set(errorMessage(e));
        this.errors.set(fieldErrors(e));
      },
    });
  }
}
