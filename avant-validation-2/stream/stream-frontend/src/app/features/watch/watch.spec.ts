import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { NEVER, of } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { StreamResponse } from '../../models/api.models';
import { ChatApi } from '../../services/chat.api';
import { RealtimeService } from '../../services/realtime.service';
import { StreamApi } from '../../services/stream.api';
import { ViewerApi } from '../../services/viewer.api';
import { PlayerBackends } from '../../shared/player-backends';
import { nativeSample, streamSample } from '../../testing';
import { WatchView } from './watch';

describe('WatchView', () => {
  async function show(stream: StreamResponse) {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: StreamApi, useValue: { get: () => of(stream) } },
        { provide: ChatApi, useValue: { history: () => of({ items: [], nextBefore: null }) } },
        { provide: RealtimeService, useValue: { open: () => ({ online: signal(true), send: () => true, close: () => undefined }) } },
        { provide: ViewerApi, useValue: { join: () => NEVER, count: () => NEVER, leave: () => undefined } },
        { provide: AuthService, useValue: { loggedIn: signal(false), isAdmin: () => false, owns: () => false, login: () => undefined } },
        { provide: PlayerBackends, useValue: { webrtc: async () => ({ close: () => undefined }), hls: async () => ({ close: () => undefined }) } },
      ],
    });
    const fixture = TestBed.createComponent(WatchView);
    fixture.componentRef.setInput('id', stream.id);
    fixture.detectChanges();
    await Promise.resolve();
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('keeps the embedded player for Twitch', async () => {
    const el = await show(streamSample());
    expect(el.querySelector('app-stream-player')).not.toBeNull();
    expect(el.querySelector('app-native-player')).toBeNull();
    expect(el.textContent).toContain('Open on Twitch');
  });

  it('uses the native player, and no iframe, for native streams', async () => {
    const el = await show(nativeSample());
    expect(el.querySelector('app-native-player video')).not.toBeNull();
    expect(el.querySelector('iframe')).toBeNull();
    expect(el.textContent).not.toContain('Open on');
  });
});
