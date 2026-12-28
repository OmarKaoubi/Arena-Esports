import { Clipboard } from '@angular/cdk/clipboard';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { ToastService } from '../../core/toast.service';
import { BroadcastInfo } from '../../models/api.models';
import { BroadcastKeys } from '../../services/broadcast-keys';
import { StreamApi } from '../../services/stream.api';
import { Confirm } from '../../shared/confirm-dialog';
import { nativeSample } from '../../testing';
import { BroadcastPage } from './broadcast';

describe('BroadcastPage', () => {
  const info: BroadcastInfo = {
    streamId: 's1', status: 'CREATED', mediaState: 'WAITING', serverUrl: 'rtmp://m:1935/live', streamPath: 'live/s1', streamKey: null,
    keyCreatedAt: null, recordingEnabled: false, interruptedAt: null, reconnectGraceSeconds: 60, instructions: ['Open OBS'],
  };
  const api = { get: vi.fn(), broadcast: vi.fn(), regenerateKey: vi.fn() };
  const confirm = { ask: vi.fn() };
  const clipboard = { copy: vi.fn() };
  const toast = { success: vi.fn(), error: vi.fn() };
  let fixture: ComponentFixture<BroadcastPage>;
  const el = () => fixture.nativeElement as HTMLElement;
  const button = (text: string) => [...el().querySelectorAll('button')].filter((b) => b.textContent!.includes(text));

  beforeEach(() => {
    vi.resetAllMocks();
    api.get.mockImplementation(() => of(nativeSample()));
    api.broadcast.mockImplementation(() => of(info));
    clipboard.copy.mockReturnValue(true);
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]), { provide: StreamApi, useValue: api }, { provide: Confirm, useValue: confirm },
        { provide: Clipboard, useValue: clipboard }, { provide: ToastService, useValue: toast },
      ],
    });
  });

  async function show() {
    fixture = TestBed.createComponent(BroadcastPage);
    fixture.componentRef.setInput('id', 's1');
    await fixture.whenStable();
    fixture.detectChanges();
  }

  it('shows the server, the hidden key and the OBS steps after creation', async () => {
    TestBed.inject(BroadcastKeys).remember({ ...info, streamKey: 's1?pass=secret' });
    await show();
    expect(el().querySelector<HTMLInputElement>('#server')!.value).toBe('rtmp://m:1935/live');
    const key = el().querySelector<HTMLInputElement>('input#key')!;
    expect(key.type).toBe('password');
    expect(el().textContent).not.toContain('secret');
    expect(el().textContent).toContain('Open OBS');
    expect(el().textContent).toContain('Waiting for OBS to connect');
    button('Copy').forEach((b) => b.click());
    expect(clipboard.copy.mock.calls).toEqual([['rtmp://m:1935/live'], ['s1?pass=secret']]);
    expect(toast.success).toHaveBeenCalledTimes(2);
  });

  it('never invents a key after a reload', async () => {
    await show();
    expect(el().querySelector('input#key')).toBeNull();
    expect(el().textContent).toContain('shown once');
  });

  it('replaces the key only after a confirmation', async () => {
    await show();
    confirm.ask.mockResolvedValue(false);
    button('Generate')[0].click();
    await fixture.whenStable();
    expect(api.regenerateKey).not.toHaveBeenCalled();

    confirm.ask.mockResolvedValue(true);
    api.regenerateKey.mockReturnValue(of({ ...info, streamKey: 's1?pass=new' }));
    button('Generate')[0].click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(el().querySelector<HTMLInputElement>('input#key')!.value).toBe('s1?pass=new');
  });

  it('offers to end a live stream, and hides the key once it is over', async () => {
    api.broadcast.mockImplementation(() => of({ ...info, status: 'ENDED', mediaState: 'OFFLINE' }));
    await show();
    expect(el().textContent).toContain('Broadcast finished');
    expect(el().querySelector('#server')).toBeNull();
  });
});
