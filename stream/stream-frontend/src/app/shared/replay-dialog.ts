import { DialogRef, DIALOG_DATA } from '@angular/cdk/dialog';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { errorMessage } from '../core/errors';
import { Platform, ReplayRequest, ReplayResponse } from '../models/api.models';
import { ReplayApi } from '../services/replay.api';

export interface ReplayDialogData { streamId: string; platform: Platform; replay?: ReplayResponse; }

@Component({
  selector: 'app-replay-dialog',
  imports: [ReactiveFormsModule],
  template: `
    <form class="modal form" [formGroup]="form" (ngSubmit)="save()">
      <h2 id="replay-title">{{ data.replay ? 'Edit replay' : 'Add replay' }}</h2>
      <label>Title <input formControlName="title" maxlength="100" /></label>
      @if (bad('title')) { <p class="field-error">Use 3 to 100 characters.</p> }
      @if (native) {
        <p class="hint">This video was recorded here. Only its title can change.</p>
      } @else {
        <label>Platform
          <select formControlName="platform"><option value="TWITCH">Twitch</option><option value="YOUTUBE_LIVE">YouTube</option></select>
        </label>
        <label>Video URL <input formControlName="replayUrl" type="url" maxlength="500" /></label>
        <p class="hint">{{ form.controls.platform.value === 'TWITCH' ? 'Like https://www.twitch.tv/videos/123456789' : 'Like https://www.youtube.com/watch?v=VIDEO_ID' }}</p>
        @if (bad('replayUrl')) { <p class="field-error">Paste the https link of the video.</p> }
        <div class="row">
          <label>Hours <input type="number" formControlName="hours" min="0" /></label>
          <label>Minutes <input type="number" formControlName="minutes" min="0" max="59" /></label>
          <label>Seconds <input type="number" formControlName="seconds" min="0" max="59" /></label>
        </div>
        @if (noDuration()) { <p class="field-error">Enter a duration above zero.</p> }
        <label>Thumbnail URL (optional) <input formControlName="thumbnailUrl" type="url" maxlength="500" /></label>
        <p class="hint">Only images from i.ytimg.com or static-cdn.jtvnw.net are accepted.</p>
      }
      @if (error()) { <p class="field-error" role="alert">{{ error() }}</p> }
      <div class="actions end">
        <button type="button" class="btn" (click)="ref.close()">Cancel</button>
        <button type="submit" class="btn btn-primary" [disabled]="saving()">{{ data.replay ? 'Save replay' : 'Add replay' }}</button>
      </div>
    </form>`,
})
export class ReplayDialog {
  protected readonly data = inject<ReplayDialogData>(DIALOG_DATA);
  protected readonly ref = inject<DialogRef<ReplayResponse>>(DialogRef);
  private readonly api = inject(ReplayApi);
  private readonly existing = this.data.replay;
  protected readonly native = this.existing?.platform === 'NATIVE';
  protected readonly saving = signal(false);
  protected readonly error = signal('');
  protected readonly noDuration = signal(false);

  private readonly length = this.existing?.durationSeconds ?? 0;
  protected readonly form = inject(FormBuilder).nonNullable.group({
    title: [this.existing?.title ?? '', [Validators.required, Validators.minLength(3)]],
    // a native stream can still get an extra link to a video hosted elsewhere
    platform: [this.existing?.platform ?? (this.data.platform === 'NATIVE' ? 'TWITCH' : this.data.platform)],
    replayUrl: [this.existing?.replayUrl ?? '', this.native ? [] : [Validators.required, Validators.pattern(/^\s*https:\/\/\S+\s*$/)]],
    hours: [Math.floor(this.length / 3600), [Validators.min(0)]],
    minutes: [Math.floor((this.length % 3600) / 60), [Validators.min(0), Validators.max(59)]],
    seconds: [this.length % 60, [Validators.min(0), Validators.max(59)]],
    thumbnailUrl: [this.existing?.thumbnailUrl ?? ''],
  });

  protected bad(name: 'title' | 'replayUrl'): boolean {
    const control = this.form.controls[name];
    return control.touched && control.invalid;
  }

  protected save(): void {
    this.form.markAllAsTouched();
    const v = this.form.getRawValue();
    const durationSeconds = Math.round((v.hours || 0) * 3600 + (v.minutes || 0) * 60 + (v.seconds || 0));
    this.noDuration.set(durationSeconds <= 0);
    if (this.form.invalid || durationSeconds <= 0 || this.saving()) return;
    const body: ReplayRequest = {
      title: v.title.trim(), platform: v.platform, replayUrl: v.replayUrl.trim(),
      thumbnailUrl: v.thumbnailUrl.trim() || null, durationSeconds,
    };
    this.saving.set(true);
    this.error.set('');
    const request = this.existing ? this.api.update(this.existing.id, body) : this.api.add(this.data.streamId, body);
    request.subscribe({
      next: (saved) => this.ref.close(saved),
      error: (e) => { this.error.set(errorMessage(e)); this.saving.set(false); },
    });
  }
}
