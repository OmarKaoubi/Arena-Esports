import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StreamRequest, StreamResponse } from '../../models/api.models';
import { nativeSample, streamSample } from '../../testing';
import { StreamForm } from './stream-form';

describe('StreamForm', () => {
  let fixture: ComponentFixture<StreamForm>;
  let saved: StreamRequest[];
  const el = () => fixture.nativeElement as HTMLElement;

  function show(initial: StreamResponse | null = null) {
    fixture = TestBed.createComponent(StreamForm);
    fixture.componentRef.setInput('initial', initial);
    saved = [];
    fixture.componentInstance.save.subscribe((r) => saved.push(r));
    fixture.detectChanges();
  }
  function fill(name: string, value: string) {
    const input = el().querySelector<HTMLInputElement>(`[formControlName=${name}]`)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }
  function choose(value: string) {
    el().querySelector<HTMLInputElement>(`input[type=radio][value=${value}]`)!.click();
    fixture.detectChanges();
  }
  function submit() {
    el().querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('creates a native stream without asking for a URL', () => {
    show();
    choose('NATIVE');
    expect(el().querySelector('[formControlName=streamUrl]')).toBeNull();
    fill('title', 'Ranked');
    fill('gameName', 'Valorant');
    el().querySelector<HTMLInputElement>('[formControlName=recordingEnabled]')!.click();
    submit();
    expect(saved).toEqual([{ title: 'Ranked', description: null, gameName: 'Valorant', gameCode: 'valorant', platform: 'NATIVE', streamUrl: null, recordingEnabled: true }]);
  });

  it('still requires a URL for Twitch and YouTube, also after switching back', () => {
    show();
    choose('NATIVE');
    choose('EXTERNAL');
    fill('title', 'Ranked');
    fill('gameName', 'Valorant');
    submit();
    expect(saved).toEqual([]);
    fill('streamUrl', 'https://www.twitch.tv/neo');
    submit();
    expect(saved[0]).toEqual({ title: 'Ranked', description: null, gameName: 'Valorant', gameCode: 'valorant', platform: 'TWITCH', streamUrl: 'https://www.twitch.tv/neo' });
  });

  it('does not let the mode change while editing', () => {
    show(nativeSample());
    const radios = [...el().querySelectorAll<HTMLInputElement>('input[type=radio]')];
    expect(radios.every((r) => r.disabled)).toBe(true);
    expect(radios.find((r) => r.checked)!.value).toBe('NATIVE');
    submit();
    expect(saved[0].platform).toBe('NATIVE');
  });

  it('edits an external stream as before', () => {
    show(streamSample());
    submit();
    expect(saved[0]).toMatchObject({ platform: 'TWITCH', streamUrl: 'https://www.twitch.tv/neo' });
  });
});
