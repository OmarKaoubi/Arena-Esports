import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MediaState } from '../models/api.models';
import { NativePlayer } from './native-player';
import { PlayerBackends, PlayerHandlers } from './player-backends';

describe('NativePlayer', () => {
  let opened: { mode: string; url: string; handlers: PlayerHandlers; closed: boolean }[];
  let fixture: ComponentFixture<NativePlayer>;
  const video = () => (fixture.nativeElement as HTMLElement).querySelector('video')!;
  const cover = () => (fixture.nativeElement as HTMLElement).querySelector('.player-cover h2')?.textContent ?? null;

  const open = (mode: string) => async (_: HTMLVideoElement, url: string, handlers: PlayerHandlers) => {
    const entry = { mode, url, handlers, closed: false };
    opened.push(entry);
    return { close: () => { entry.closed = true; } };
  };

  beforeEach(() => {
    vi.useFakeTimers();
    opened = [];
    TestBed.configureTestingModule({ providers: [{ provide: PlayerBackends, useValue: { webrtc: open('webrtc'), hls: open('hls') } }] });
  });
  afterEach(() => vi.useRealTimers());

  async function show(live: boolean, mediaState: MediaState) {
    fixture = TestBed.createComponent(NativePlayer);
    fixture.componentRef.setInput('live', live);
    await state(mediaState);
  }
  async function state(mediaState: MediaState) {
    fixture.componentRef.setInput('playback', { webrtcUrl: 'W', hlsUrl: 'H', mediaState, recordingEnabled: false });
    await pass(0);
  }
  async function pass(ms: number) {
    fixture.detectChanges();
    await vi.advanceTimersByTimeAsync(ms);
    fixture.detectChanges();
  }
  let frames = 0;
  async function picture() {
    frames++;
    Object.assign(video(), { getVideoPlaybackQuality: () => ({ totalVideoFrames: frames }) });
    await pass(500);
  }

  it('starts with WebRTC and shows the picture', async () => {
    await show(true, 'ONLINE');
    expect(opened.map((o) => [o.mode, o.url])).toEqual([['webrtc', 'W']]);
    expect(cover()).toBe('Connecting');
    await picture();
    expect(cover()).toBeNull();
    expect(video().muted).toBe(true);
  });

  it('falls back to HLS when WebRTC shows nothing', async () => {
    await show(true, 'ONLINE');
    await pass(12_000);
    expect(opened.map((o) => o.mode)).toEqual(['webrtc', 'hls']);
    expect(opened[0].closed).toBe(true);
    expect(opened[1].url).toBe('H');
  });

  it('is not fooled by a running clock without pictures', async () => {
    await show(true, 'ONLINE');
    await picture();
    Object.defineProperty(video(), 'currentTime', { value: 99, configurable: true });
    video().dispatchEvent(new Event('timeupdate'));
    await pass(5000);
    expect(cover()).toBe('Reconnecting');
    await pass(11_000);
    expect(opened.map((o) => o.mode)).toEqual(['webrtc', 'hls']);
  });

  it('gives up on WebRTC sooner when it keeps failing', async () => {
    await show(true, 'ONLINE');
    for (let i = 0; i < 3; i++) opened[0].handlers.error('B-frames');
    await pass(500);
    expect(opened.map((o) => o.mode)).toEqual(['webrtc', 'hls']);
  });

  it('does not connect while offline', async () => {
    await show(false, 'WAITING');
    expect(opened).toEqual([]);
    expect(cover()).toBe('Offline');
  });

  it('waits for the streamer without blaming WebRTC, then resumes', async () => {
    await show(true, 'ONLINE');
    await picture();
    await state('INTERRUPTED');
    await pass(30_000);
    expect(cover()).toBe('Signal lost');
    expect(opened.length).toBe(1);
    await state('ONLINE');
    expect(cover()).toBe('Reconnecting');
    await picture();
    expect(cover()).toBeNull();
  });

  it('shows a connection error and releases everything when it goes away', async () => {
    await show(true, 'ONLINE');
    await picture();
    opened[0].handlers.error('peer connection closed');
    await pass(0);
    expect(cover()).toBe('Reconnecting');
    fixture.destroy();
    expect(opened[0].closed).toBe(true);
  });
});
