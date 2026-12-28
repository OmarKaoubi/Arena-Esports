import { Component, OnInit, computed, inject, input, output } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Platform, StreamRequest, StreamResponse } from '../../models/api.models';
import { toGameCode } from '../../shared/format';

const trimmed = (min: number) => (c: AbstractControl<string>): ValidationErrors | null =>
  c.value.trim().length >= min ? null : { short: true };

@Component({
  selector: 'app-stream-form',
  imports: [ReactiveFormsModule],
  template: `
    <form class="form panel" [formGroup]="form" (ngSubmit)="submit()">
      <label>Title <input formControlName="title" maxlength="100" /></label>
      @if (bad('title')) { <p class="field-error">{{ serverErrors()['title'] ?? 'Use 3 to 100 characters.' }}</p> }
      <label>Description <textarea formControlName="description" rows="4" maxlength="1000"></textarea></label>
      <label>Game <input formControlName="gameName" maxlength="100" list="games" /></label>
      <datalist id="games">
        @for (g of suggestions; track g) { <option [value]="g"></option> }
      </datalist>
      @if (bad('gameName')) { <p class="field-error">Enter a game name with at least one letter or digit.</p> }
      <label>Platform
        <select formControlName="platform"><option value="TWITCH">Twitch</option><option value="YOUTUBE_LIVE">YouTube Live</option></select>
      </label>
      <label>Stream URL <input formControlName="streamUrl" type="url" maxlength="500" /></label>
      <p class="hint">{{ platform() === 'TWITCH' ? 'Your channel, like https://www.twitch.tv/yourname' : 'The live video, like https://www.youtube.com/watch?v=VIDEO_ID' }}</p>
      @if (bad('streamUrl')) { <p class="field-error">{{ serverErrors()['streamUrl'] ?? 'Paste an https Twitch or YouTube link.' }}</p> }
      @if (locked()) { <p class="hint">Platform and URL cannot change after a stream has started.</p> }
      @if (error()) { <p class="field-error" role="alert">{{ error() }}</p> }
      <div class="actions end">
        <ng-content />
        <button type="submit" class="btn btn-primary" [disabled]="saving()">{{ initial() ? 'Save changes' : 'Create stream' }}</button>
      </div>
    </form>`,
})
export class StreamForm implements OnInit {
  readonly initial = input<StreamResponse | null>(null);
  readonly saving = input(false);
  readonly error = input('');
  readonly serverErrors = input<Record<string, string>>({});
  readonly save = output<StreamRequest>();

  protected readonly suggestions = ['Valorant', 'League of Legends', 'Counter-Strike 2', 'Fortnite', 'Rocket League', 'Dota 2', 'EA SPORTS FC'];
  protected readonly locked = computed(() => !!this.initial() && this.initial()!.status !== 'CREATED');

  protected readonly form = inject(FormBuilder).nonNullable.group({
    title: ['', trimmed(3)],
    description: [''],
    gameName: ['', [Validators.required, (c: AbstractControl<string>) => (toGameCode(c.value) ? null : { code: true })]],
    platform: ['TWITCH' as Platform],
    streamUrl: ['', [Validators.required, Validators.pattern(/^\s*https:\/\/\S+\s*$/)]],
  });
  protected readonly platform = toSignal(this.form.controls.platform.valueChanges, { initialValue: 'TWITCH' as Platform });

  /** The editor renders this form only once the stream to edit has arrived. */
  ngOnInit(): void {
    const s = this.initial();
    if (!s) return;
    this.form.setValue({ title: s.title, description: s.description ?? '', gameName: s.gameName, platform: s.platform, streamUrl: s.streamUrl });
    if (s.status !== 'CREATED') {
      this.form.controls.platform.disable();
      this.form.controls.streamUrl.disable();
    }
  }

  protected bad(name: 'title' | 'gameName' | 'streamUrl'): boolean {
    const control = this.form.controls[name];
    return (control.touched && control.invalid) || !!this.serverErrors()[name];
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.saving()) return;
    const v = this.form.getRawValue();
    const original = this.initial();
    this.save.emit({
      title: v.title.trim(),
      description: v.description.trim() || null,
      gameName: v.gameName.trim(),
      // keep the stored code unless the game itself changed
      gameCode: original && original.gameName === v.gameName.trim() ? original.gameCode : toGameCode(v.gameName),
      platform: v.platform,
      streamUrl: v.streamUrl.trim(),
    });
  }
}
