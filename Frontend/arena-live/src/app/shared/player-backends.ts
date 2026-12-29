import { Injectable } from '@angular/core';

export interface PlayerHandlers {
  /** The connection failed. The backend keeps retrying by itself unless it was closed. */
  error: (message: string) => void;
}

export interface PlayerConnection { close(): void; }

const HLS_RETRY_MS = 3000;

/** The two ways to play a native stream. Separate from the component so that tests can replace them. */
@Injectable({ providedIn: 'root' })
export class PlayerBackends {
  /** Under a second of delay. Uses the reader published with MediaMTX, which reconnects every 2 seconds. */
  async webrtc(video: HTMLVideoElement, url: string, handlers: PlayerHandlers): Promise<PlayerConnection> {
    await import('../../vendor/mediamtx/reader.js');
    const reader = new window.MediaMTXWebRTCReader({
      url,
      onError: handlers.error,
      onTrack: (event) => {
        if (video.srcObject !== event.streams[0]) video.srcObject = event.streams[0];
        play(video);
      },
    });
    return {
      close: () => {
        reader.close();
        video.srcObject = null;
      },
    };
  }

  /** A few seconds of delay, but works through strict firewalls and with B-frames. */
  async hls(video: HTMLVideoElement, url: string, handlers: PlayerHandlers): Promise<PlayerConnection> {
    const { default: Hls } = await import('hls.js');
    let closed = false;
    let retry: ReturnType<typeof setTimeout> | undefined;
    let stop: () => void = () => undefined;

    const failed = (message: string) => {
      if (closed) return;
      stop();
      handlers.error(message);
      clearTimeout(retry);
      retry = setTimeout(start, HLS_RETRY_MS);
    };
    const start = () => {
      if (Hls.isSupported()) {
        const hls = new Hls({ lowLatencyMode: true });
        hls.on(Hls.Events.MANIFEST_PARSED, () => play(video));
        hls.on(Hls.Events.ERROR, (_, data) => {
          if (data.fatal) failed(data.details);
        });
        hls.loadSource(url);
        hls.attachMedia(video);
        stop = () => hls.destroy();
      } else {
        // Safari on iPhone plays HLS without any library
        const onError = () => failed('HLS playback failed');
        video.addEventListener('error', onError);
        video.src = url;
        play(video);
        stop = () => {
          video.removeEventListener('error', onError);
          video.removeAttribute('src');
          video.load();
        };
      }
    };
    start();
    return {
      close: () => {
        closed = true;
        clearTimeout(retry);
        stop();
      },
    };
  }
}

/** Browsers may refuse to start a video by themselves; the controls stay available then. */
function play(video: HTMLVideoElement): void {
  video.play()?.catch(() => undefined);
}
