import { StreamResponse } from './models/api.models';

/** Sample data for tests. */
export function streamSample(changes: Partial<StreamResponse> = {}): StreamResponse {
  return {
    id: 's1', streamerId: 'u1', streamerName: 'neo', title: 'Ranked', description: null, gameCode: 'valorant',
    gameName: 'Valorant', platform: 'TWITCH', thumbnailUrl: null, status: 'CREATED', startedAt: null, endedAt: null,
    durationSeconds: null, viewerCount: 0, streamUrl: 'https://www.twitch.tv/neo', embedUrl: 'https://player.twitch.tv/?channel=neo',
    playback: null, ...changes,
  } as StreamResponse;
}

export const nativeSample = (changes: Partial<StreamResponse> = {}) => streamSample({
  platform: 'NATIVE', streamUrl: null, embedUrl: null,
  playback: { webrtcUrl: 'http://m/webrtc/s1/whep', hlsUrl: 'http://m/live/s1/index.m3u8', mediaState: 'WAITING', recordingEnabled: false },
  ...changes,
});
