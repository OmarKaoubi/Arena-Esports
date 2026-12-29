import { Component, OnInit, computed, inject, input, output } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Platform, StreamRequest, StreamResponse } from '../../models/api.models';
import { toGameCode } from '../../shared/format';
import { GameArt } from '../../shared/game-art';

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
        @for (g of suggestions(); track g) { <option [value]="g"></option> }
      </datalist>
      @if (bad('gameName')) { <p class="field-error">Enter a game name with at least one letter or digit.</p> }
      <fieldset class="mode">
        <legend>Where do you broadcast?</legend>
        <div class="segmented" role="radiogroup">
          <label><input type="radio" formControlName="mode" value="EXTERNAL" />External platform</label>
          <label><input type="radio" formControlName="mode" value="NATIVE" />Native, on Arena Live</label>
        </div>
      </fieldset>
      @if (isNative()) {
        <p class="hint">OBS sends your video straight to this site. After you create the stream, you get the server address and the key to paste into OBS.</p>
        <label class="check"><input type="checkbox" formControlName="recordingEnabled" />Record this stream and publish it as a replay when it ends</label>
        @if (initial()) { <p class="hint">The broadcasting mode and the recording choice are fixed when a stream is created.</p> }
      } @else {
        <label>Platform
          <select formControlName="platform"><option value="TWITCH">Twitch</option><option value="YOUTUBE_LIVE">YouTube Live</option></select>
        </label>
        <label>Stream URL <input formControlName="streamUrl" type="url" maxlength="500" /></label>
        <p class="hint">{{ platform() === 'TWITCH' ? 'Your channel, like https://www.twitch.tv/yourname' : 'The live video, like https://www.youtube.com/watch?v=VIDEO_ID' }}</p>
        @if (bad('streamUrl')) { <p class="field-error">{{ serverErrors()['streamUrl'] ?? 'Paste an https Twitch or YouTube link.' }}</p> }
        @if (locked()) { <p class="hint">Platform and URL cannot change after a stream has started.</p> }
      }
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
  /** Tells the page around the form which guide to show. */
  readonly nativeMode = output<boolean>();

  private readonly fallbackGames = ['Valorant', 'League of Legends', 'Counter-Strike 2', 'Fortnite', 'Rocket League', 'Dota 2', 'EA SPORTS FC'];
  private readonly catalogue = inject(GameArt);
  protected readonly suggestions = computed(() => (this.catalogue.names().length ? this.catalogue.names() : this.fallbackGames));
  protected readonly locked = computed(() => !!this.initial() && this.initial()!.status !== 'CREATED');

  protected readonly form = inject(FormBuilder).nonNullable.group({
    title: ['', trimmed(3)],
    description: [''],
    gameName: ['', [Validators.required, (c: AbstractControl<string>) => (toGameCode(c.value) ? null : { code: true })]],
    mode: ['EXTERNAL' as 'EXTERNAL' | 'NATIVE'],
    recordingEnabled: [false],
    platform: ['TWITCH' as Platform],
    streamUrl: ['', [Validators.required, Validators.pattern(/^\s*https:\/\/\S+\s*$/)]],
  });
  protected readonly platform = toSignal(this.form.controls.platform.valueChanges, { initialValue: 'TWITCH' as Platform });

  private readonly mode = toSignal(this.form.controls.mode.valueChanges, { initialValue: 'EXTERNAL' as const });
  protected readonly isNative = computed(() => this.mode() === 'NATIVE');

  constructor() {
    this.form.controls.mode.valueChanges.pipe(takeUntilDestroyed()).subscribe((mode) => {
      // A disabled field is not validated, so a native stream needs no URL
      const url = this.form.controls.streamUrl;
      if (mode === 'NATIVE') url.disable();
      else url.enable();
      this.nativeMode.emit(mode === 'NATIVE');
    });
  }

  /** The editor renders this form only once the stream to edit has arrived. */
  ngOnInit(): void {
    const s = this.initial();
    if (!s) return;
    this.form.patchValue({
      title: s.title, description: s.description ?? '', gameName: s.gameName,
      mode: s.playback ? 'NATIVE' : 'EXTERNAL', recordingEnabled: s.playback?.recordingEnabled ?? false,
      platform: s.playback ? 'TWITCH' : s.platform, streamUrl: s.streamUrl ?? '',
    });
    this.form.controls.mode.disable({ emitEvent: false });
    this.form.controls.recordingEnabled.disable();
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
      ...(v.mode === 'NATIVE'
        ? { platform: 'NATIVE' as const, streamUrl: null, recordingEnabled: v.recordingEnabled }
        : { platform: v.platform, streamUrl: v.streamUrl.trim() }),
    });
  }
}
